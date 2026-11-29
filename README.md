# 📖 Lexicon — English Dictionary & Vocabulary Learning App

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin%202.0-blue.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blueviolet.svg)](https://developer.android.com/jetpack/compose)
[![Material3](https://img.shields.io/badge/Design-Material%203-orange.svg)](https://m3.material.io)
[![GitHub release](https://img.shields.io/github/v/release/shinnosuke14202/english-dictionary)](https://github.com/shinnosuke14202/english-dictionary/releases)
[![License](https://img.shields.io/badge/License-MIT-lightgrey.svg)](LICENSE)

A feature-rich, offline-capable Android vocabulary learning application built with **Jetpack Compose**, **Material 3**, and **Room**. Lexicon combines multi-source dictionary search, native offline caching, interactive study games, and an intelligent **SuperMemo SM-2 Spaced Repetition System (SRS)** to help learners expand their English vocabulary systematically.

---

## ✨ Feature Highlights

### 🔍 Dictionary & Vocabulary Search
- **Multi-Source Fallback Pipeline**:
  1. `FreeDictionaryAPI.com` *(Primary REST API with full definitions, IPA, quotes, and examples)*
  2. `FreeDictionaryAPI.dev`
  3. `Wiktionary REST API`
  4. `Cambridge Dictionary` *(Optional web scraper)*
- **100% Offline Search Caching**: All looked-up definitions are automatically saved to local Room database for instant offline access.
- **Single-Page Multi-Meaning Layout**: Displays all definitions, parts of speech, example sentences, synonyms, antonyms, and literary quotes on 1 unified detail view.
- **TTS & Audio Pronunciation**: Listen to words with 1.0x and 0.75x slow speed controls, with configurable **US (American)** vs **UK (British)** voice accents.
- **Auto-Dismiss Keyboard**: Software keyboard automatically closes on search submission, keeping results clear and unobscured.
- **Deduplicated Bookmarks**: Saved words are deduplicated cleanly by title—no multi-sense duplicates.

### 🧠 Spaced Repetition (SM-2 SRS) Study Hub
- **SuperMemo SM-2 Algorithm**: Science-backed spaced repetition scheduling with quality ratings:
  - `Again (<10m)` • `Hard (1d)` • `Good (3d+)` • `Easy (7d+)`
- **Mastery Tracker**: Categorizes words into `New`, `Learning`, `Due Today`, and `Mastered` stages.
- **Auto-Collapsible Dashboard**: Collapses stats automatically when scrolling through flashcard lists for maximum screen real estate.
- **10-Word Batched Rounds**: Study cards in manageable 10-word rounds with 3D card flips, pronunciation audio, and completion summaries.

### 🎮 Interactive Learning Games
1. **Flashcard Review**: 3D animated flip cards with instant SRS quality grading.
2. **Multiple-Choice Quiz**: Test definition recall against distractor choices.
3. **Word Match Game**: Interactive 6-pair tile matching game with live timer and celebratory sound effects.
4. **Sentence Quiz (Fill-in-the-Blank)**: Test vocabulary in context by choosing the correct word to fill in missing example sentence blanks.

### 🎨 Customization & Productivity
- **In-App GitHub Auto-Updater**: Checks [GitHub Releases](https://github.com/shinnosuke14202/english-dictionary/releases) for new version APKs (`v1.3.1`) and prompts 1-tap download and update.
- **Dynamic Theme Palette**:
  - `Indigo Modern` (`#5B5FEF`)
  - `Emerald Green` (`#58CC02`)
  - `Sunset Orange` (`#FF6B00`)
  - `Berry Violet` (`#8B5CF6`)
- **Real-Time Theme Switching**: Instant live theme updates between `System Default`, `Light Mode`, and `Dark Mode` without app restarts.
- **Daily Word Reminder**: Scheduled AlarmManager notifications with a daily word and definition.
- **JSON Backup & Share**: Export complete vocabulary decks to JSON and share across devices.

---

## 🛠 Tech Stack & Architecture

Lexicon follows official **Android Architecture Guidelines (MVVM + Clean Architecture)** with unidirectional data flow (UDF).

| Component | Technology / Library |
| :--- | :--- |
| **Language** | Kotlin 2.0 |
| **UI Framework** | Jetpack Compose + Material 3 |
| **Architecture** | MVVM (Model-View-ViewModel) + StateFlow |
| **Local Database** | Room (SQLite ORM) with TypeConverters |
| **Networking** | OkHttp 4 + Jsoup + Datamuse Autocomplete API |
| **Media Playback** | Media3 ExoPlayer + Android TextToSpeech (TTS) |
| **Updates** | GitHub Releases REST API |
| **Async / Threading** | Kotlin Coroutines + Flow |
| **Navigation** | Jetpack Navigation Compose |
| **Preferences** | Android SharedPreferences + StateFlow |

---

## 📸 Application Structure

```
com.example.dictionary/
├── data/
│   ├── local/           # Room Database, DAOs, Word & Flashcard Repositories
│   └── preferences/     # SettingsManager & SharedPreferences StateFlows
├── features/
│   ├── flashcard/       # FlashcardViewModel & SRS Algorithm
│   └── word/            # WordViewModel & Dictionary Search Logic
├── model/               # Room Entities (Word, Flashcard) & Domain Models
├── network/             # FreeDictionaryAPI, Wiktionary, Cambridge Scraper, OkHttp
├── receiver/            # DailyWordReceiver (BroadcastReceiver)
├── ui/
│   ├── components/      # DesignComponents (AppCard, AppSearchBar, AppButton)
│   ├── navigation/      # NavGraph, Screen Sealed Classes
│   ├── screens/         # Search, Detail, Flashcard, Quiz, MatchGame, SentenceQuiz, Settings
│   └── theme/           # Color, Theme, Type, Dynamic Accent Palette
└── utils/               # AppUpdateManager, TtsHelper, NotificationHelper, BackupManager
```

---

## 🚀 Getting Started & Build Instructions

### Prerequisites
- Android Studio Ladybug (2024.2) or newer
- JDK 17
- Android SDK 35 (Minimum SDK 26+)

### Installation
1. **Clone the repository**:
   ```bash
   git clone https://github.com/shinnosuke14202/english-dictionary.git
   cd english-dictionary
   ```
2. **Open in Android Studio** and sync Gradle dependencies.
3. **Build and compile Kotlin**:
   ```bash
   ./gradlew :app:compileDebugKotlin
   ```
4. **Run on Device or Emulator**:
   ```bash
   ./gradlew :app:installDebug
   ```

---

## 📄 License & Disclaimer

This project is open-source under the MIT License. Intended for educational and personal vocabulary learning purposes.
