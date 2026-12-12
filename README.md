<p align="center">
  <img src="docs/play-store/feature-banner.jpg" alt="Cadence — Live Speech Coach & Voice-Synced Teleprompter" width="100%" />
</p>

<h1 align="center">Cadence</h1>

<p align="center">
  <strong>Speak with clarity, natural pacing, and zero crutch words.</strong>
</p>

> **Project & Maintainer Note:** This Android app was originally vibe-coded for its first working version. Contributors and someone interested in stepping in as project manager / maintainer to help refine and evolve the codebase are very welcome!

---

## Play Store Listing Preview

**App Name:** Cadence  
**Short Description:** Live adlib speech coach, voice-synced teleprompter, and word redundancy tracker.

### About this app

Speak clearly, stay on pace, and drop verbal crutches in real time. **Cadence** turns your Android phone or tablet into a live broadcast studio console—built for podcast hosts, speakers, educators, creators, and anyone practicing adlib delivery or scripted talks.

Whether you are improvising an episode or reading a prepared script off teleprompter glass, Cadence listens as you speak, highlights patterns on the spot, and helps you tighten every sentence without breaking your flow.

#### Key Features

- **Full-Screen Live Speech Transcript**  
  Watch your spoken sentences appear in real time with instant visual highlights for repeated words, filler words (like *"um"*, *"like"*, *"basically"*), and long run-on phrasing—taking up the main screen while listening so you never lose focus.

- **Voice-Synced Teleprompter & Mirror Modes**  
  Paste or import `.txt` / `.md` scripts and switch to **Read Script** mode. Cadence tracks your voice automatically and scrolls ahead hands-free, with 1-tap horizontal mirror, vertical flip, and 180° rotation for physical beamsplitter teleprompter rigs.

- **5-Level Word Repetition Heatmap & Synonym Coach**  
  See repeated words glow warmer as you overuse them during a take. Tap any word on the transcript or heatmap to get stronger synonym swaps, harsh-tone guidance, and one-tap **Ignore** or **Always Watch** word rules.

- **Sentence Polish & Pacing Telemetry**  
  Spot run-on sentences, long-pause alerts, average word length, and live **Words Per Minute (WPM)** cadence, plus optional word countdown targets and silent **Practice Input** / sample takes for quiet rehearsals.

- **Multi-Speaker Progress & Local History**  
  Switch between speaker profiles (such as Host and Co-Host/Guest) and track lifetime vocabulary frequency, WPM trends, and completed session summaries saved locally on your device via Room SQLite.

- **Custom Themes & Full Color Pickers**  
  Choose **Obsidian Dark**, **OLED Black**, or **Daylight Paper**, or customize surfaces, coaching accents, and all 5 repetition glow colors with live visual color pickers and hex controls.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/play-store/screenshot-1-live-transcript.png" alt="Full-Screen Live Transcript" width="100%" />
      <br />
      <sub><strong>Full-Screen Live Transcript</strong><br />Catch repeated words &amp; fillers live</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/play-store/screenshot-2-voice-teleprompter.png" alt="Voice-Synced Teleprompter" width="100%" />
      <br />
      <sub><strong>Voice-Synced Teleprompter</strong><br />Hands-free scrolling &amp; mirror flip</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/play-store/screenshot-3-word-coach.png" alt="Smart Word & Tone Coach" width="100%" />
      <br />
      <sub><strong>Smart Word &amp; Tone Coach</strong><br />Heatmap chips, swaps &amp; polish</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/play-store/screenshot-4-progress-themes.png" alt="Progress & Custom UI" width="100%" />
      <br />
      <sub><strong>Progress &amp; Custom UI</strong><br />Speaker stats &amp; custom palettes</sub>
    </td>
  </tr>
</table>

---

## Tech Stack & Building Locally

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Persistence:** Room (SQLite lifetime word counts & session summaries) + Jetpack DataStore (appearance & coaching preferences)
- **Audio & Speech:** Android `SpeechRecognizer` with multi-provider recovery & on-device fallback
- **Build System:** Gradle (`9.9.4`) with Kotlin DSL & automated signed APK releases via GitHub Actions

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```
