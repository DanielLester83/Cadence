package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import com.example.data.local.CadenceDatabase
import com.example.data.preferences.AppearancePreferences
import com.example.data.ram.RamWordTokenizer
import com.example.data.repository.CadenceRepository
import com.example.domain.plugin.LanguagePluginRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CadenceApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: CadenceDatabase by lazy { CadenceDatabase.getInstance(this) }
    val preferences: AppearancePreferences by lazy { AppearancePreferences(this) }
    val repository: CadenceRepository by lazy { CadenceRepository(database.cadenceDao(), preferences) }
    val ramTokenizer: RamWordTokenizer by lazy { RamWordTokenizer() }
    val pluginRegistry: LanguagePluginRegistry by lazy { LanguagePluginRegistry() }

    override fun onCreate() {
        super.onCreate()
        // Trigger lazy database open so Callback.onOpen runs seedDefaults once
        appScope.launch {
            database.cadenceDao().getActiveSpeaker()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            flushRamBufferToSql("Low RAM Trim (level $level)")
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        flushRamBufferToSql("System Low Memory")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    fun flushRamBufferToSql(reason: String) {
        val deltas = ramTokenizer.drainPendingDeltas()
        if (deltas.isEmpty()) {
            ramTokenizer.markFlushed(reason)
            return
        }
        appScope.launch {
            val activeSpeakerId = repository.getActiveSpeaker()?.id ?: 1L
            val lexicon = repository.observeCustomLexicon().first()
            val alwaysTracked = lexicon
                .filter { it.entryType == com.example.data.local.LexiconEntryType.ALWAYS_TRACK }
                .map { it.word }
                .toSet()
            repository.flushWordDeltasToSql(
                speakerId = activeSpeakerId,
                deltas = deltas,
                alwaysTrackedWords = alwaysTracked
            )
            ramTokenizer.markFlushed(reason)
        }
    }
}
