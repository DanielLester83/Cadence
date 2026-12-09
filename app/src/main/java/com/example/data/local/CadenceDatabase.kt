package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CadenceConverters {
    @TypeConverter
    fun fromLexiconEntryType(value: LexiconEntryType): String = value.name

    @TypeConverter
    fun toLexiconEntryType(value: String): LexiconEntryType =
        runCatching { LexiconEntryType.valueOf(value) }.getOrDefault(LexiconEntryType.BLOCKLIST)
}

@Database(
    entities = [
        WordFrequencyEntity::class,
        SpeakerProfileEntity::class,
        SessionSummaryEntity::class,
        CustomLexiconEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(CadenceConverters::class)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun cadenceDao(): CadenceDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null
        private val seedMutex = Mutex()

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): CadenceDatabase {
            lateinit var db: CadenceDatabase
            db = Room.databaseBuilder(
                context.applicationContext,
                CadenceDatabase::class.java,
                "cadence_speech.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(db.cadenceDao())
                        }
                    }

                    override fun onOpen(sqliteDb: SupportSQLiteDatabase) {
                        super.onOpen(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedMutex.withLock {
                                db.cadenceDao().ensureSingleDefaultSpeaker()
                            }
                        }
                    }
                })
                .build()
            return db
        }

        suspend fun seedDefaults(dao: CadenceDao) = seedMutex.withLock {
            dao.ensureSingleDefaultSpeaker()
            val defaultBlocklist = listOf(
                "the", "is", "a", "an", "and", "to", "of", "in", "it", "that",
                "for", "on", "with", "as", "at", "by", "this", "be", "are", "was",
                "were", "or", "but", "from", "have", "has", "had", "not", "they",
                "we", "you", "i", "he", "she", "my", "our", "your", "their"
            ).map {
                CustomLexiconEntity(
                    word = it,
                    entryType = LexiconEntryType.BLOCKLIST,
                    note = "Default stop-word"
                )
            }
            val defaultAlwaysTrack = listOf(
                "like", "ah", "um", "uh", "er", "basically", "actually",
                "literally", "right", "so", "honestly", "obviously"
            ).map {
                CustomLexiconEntity(
                    word = it,
                    entryType = LexiconEntryType.ALWAYS_TRACK,
                    note = "Default filler / crutch word"
                )
            }
            val defaultCustomSynonyms = listOf(
                CustomLexiconEntity(
                    word = "awesome",
                    entryType = LexiconEntryType.CUSTOM_SYNONYM,
                    synonymsCsv = "compelling, remarkable, standout, energizing",
                    note = "Podcast energy upgrade"
                ),
                CustomLexiconEntity(
                    word = "thing",
                    entryType = LexiconEntryType.CUSTOM_SYNONYM,
                    synonymsCsv = "factor, element, mechanism, shift, concept",
                    note = "Precision noun replacement"
                )
            )
            dao.insertLexiconEntriesIgnore(defaultBlocklist + defaultAlwaysTrack + defaultCustomSynonyms)
        }
    }
}
