# 📚 English Dictionary & Learning App

A modern, minimalist Android dictionary application built with **Jetpack Compose** and **Material 3**. More than just a dictionary, it features an intelligent study system using **Spaced Repetition (SM-2 Algorithm)** to help you master new vocabulary effectively.

---

## ✨ Features

### 🔍 Smart Search
- **Instant Suggestions**: Real-time word suggestions as you type.
- **Rich Definitions**: View word types, IPA transcriptions, and multiple meanings.
- **Audio Pronunciation**: Listen to high-quality pronunciations for every word.
- **Example Sentences**: See how words are used in context.

### 🧠 Intelligent Study System
- **Anki-style Flashcards**: Interactive study sessions with beautiful 3D flip animations.
- **Spaced Repetition (SM-2)**: Algorithm-based scheduling that tracks your mastery and shows words exactly when you need to review them.
- **Learning Dashboard**: Track your "Due Today" words and overall progress.
- **Vocabulary Quiz**: Test your recall with dynamic multiple-choice quizzes.
- **Review All**: Study your entire collection anytime, regardless of due dates.

### 🛠 Productivity & Customization
- **Bulk Management**: Long-press to multi-select items in History or Bookmarks for bulk deletion or adding to Study.
- **History Transfer**: Instantly move multiple words from your search history into your study cycle.
- **Dark Mode**: Fully supports native dark theme for comfortable night-time reading.
- **Edge-to-Edge**: A modern, immersive UI that respects system bars and notches.

---

## 📸 Screenshots

| Search & Discovery | Meaning & Study | Quiz & Progress |
| :---: | :---: | :---: |
| ![Search Screen](./screenshots/Screenshot_20260722_205840.png) | ![Detail Screen](./screenshots/Screenshot_20260722_205920.png) | ![Quiz Screen](./screenshots/Screenshot_20260722_205932.png) |
| ![Bookmark Screen](./screenshots/Screenshot_20260722_205943.png) | ![Study Dashboard](./screenshots/Screenshot_20260722_210015.png) | |

---

## 🚀 Tech Stack

- **UI**: Jetpack Compose & Material 3
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room (Local caching & Flashcards)
- **Networking**: OkHttp & Jsoup (Scraping Cambridge Dictionary)
- **Media**: Media3 ExoPlayer (Audio)
- **Dependency Management**: Version Catalog (TOML)

---

## 📝 Disclaimer

This project is intended **solely for educational and personal study purposes**.

- The app scrapes word definitions from the [Cambridge Dictionary](https://dictionary.cambridge.org/).
- Scraping data from third-party sites may violate their terms of service. Please be aware of the legal implications if you choose to modify or redistribute this app.
