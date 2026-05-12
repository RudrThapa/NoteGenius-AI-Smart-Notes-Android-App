# NoteGenius – AI Smart Notes Android App

An AI-powered smart notes Android application built using **Kotlin** and **Jetpack Compose** with modern Android development practices.
The app helps users create, manage, summarize, organize, and export notes efficiently using AI-powered features and offline-first architecture.

---

# Features

* AI-powered note summarization using Gemini API
* Offline note storage using RoomDB
* Create, edit, delete, and pin notes
* Voice-to-text note creation
* Reminder notifications
* PDF export and sharing
* Search and filter notes
* Undo delete functionality
* Dark mode support
* Persistent user settings
* Material 3 Jetpack Compose UI
* MVVM architecture implementation

---

# Tech Stack

* Kotlin
* Jetpack Compose
* MVVM Architecture
* RoomDB
* StateFlow & Coroutines
* Gemini API
* Android Notifications
* Speech Recognition
* PDFDocument API
* Material 3

---

# Architecture

The application follows an MVVM-based architecture with separation of concerns between UI, ViewModel, Repository, and local database layers.

```text
UI (Jetpack Compose)
        ↓
ViewModel
        ↓
Repository
        ↓
RoomDB / Gemini API
```

---
# Project Structure

```text
com.rudroid.notegenius

├── data
│   ├── local
│   ├── remote
│   └── repository
│
├── ui
│   └── theme
│
├── viewmodel
│
├── notifications
│
├── utils
│
└── MainActivity.kt
```

---

# Key Functionalities

## AI Summary Generation

Generates concise summaries from long notes using Gemini API integration.

## Voice Notes

Allows users to create notes using Android Speech Recognition.

## Reminder Notifications

Schedules note reminders using AlarmManager and BroadcastReceiver.

## PDF Export

Exports notes into shareable PDF documents.

## Offline-First Storage

Uses RoomDB for persistent local note management.

---

# Installation

1. Clone the repository

```bash
git clone https://github.com/RudrThapa/NoteGenius-AI-Smart-Notes-Android-App.git
```

2. Open the project in Android Studio

3. Sync Gradle dependencies

4. Run the application on an emulator or Android device

---

# Future Improvements

* Firebase Authentication
* Cloud synchronization
* AI-based categorization
* Rich text editor
* Image-to-text support
* Multi-device sync
* Compose animations
* Hilt dependency injection

---

# Author

Rudra Thapa

Android Developer | Kotlin | Jetpack Compose | MVVM

---

# License

This project is developed for educational and portfolio purposes.
