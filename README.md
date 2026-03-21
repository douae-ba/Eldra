<div align="center">
<img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white"/>
<img src="https://img.shields.io/badge/Language-Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white"/>
<img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?style=for-the-badge&logo=firebase&logoColor=black"/>
<img src="https://img.shields.io/badge/Architecture-MVVM-6200EE?style=for-the-badge"/>
<img src="https://img.shields.io/badge/Status-Completed-success?style=for-the-badge"/>
   <br/>

# 💊 Eldra
### Medication Management Mobile App for the Elderly


</div>

---

## 📋 Table of Contents

- [About](#-about)
- [Features](#-features)
- [Architecture](#-architecture)
- [Tech Stack](#-tech-stack)
- [Demo](#-demo)
- [Report](#-report)
- [Installation](#-installation)
- [Project Structure](#-project-structure)
- [Team](#-team)

---

## 🎯 About

**Eldra** is an Android application designed to simplify daily medication management for elderly people. It provides a **dual interface** tailored to two distinct user profiles:

| 👴 Elderly Person (Supervised) | 🧑‍⚕️ Caregiver (Supervisor) |
|---|---|
| Simplified, visual interface | Full supervision dashboard |
| One-tap medication confirmation | Real-time intake tracking |
| Clear notifications with medication photo | Missed dose & low stock alerts |
| Ultra-simple navigation (max 3 taps) | Manage multiple patients at once |

> **Context**: In Morocco, the proportion of people aged 60 and over is projected to rise from 11% in 2020 to nearly 23% by 2050. Eldra addresses this public health challenge by improving medication adherence and reducing the burden on caregivers.

---

## ✨ Features

### 👤 Account Management
- Registration with role selection (Supervisor / Supervised)
- Secure email/password authentication via Firebase Auth
- Persistent sessions with explicit logout

### 🔗 Relationship Management
- Add a supervised person using their unique ID
- Invitation system (accept / decline)
- Manage multiple supervised users from a single account

### 💊 Medication Management
- Add medications by **barcode scan** (OpenFoodFacts API) or manual entry
- Configure intake schedules and frequencies
- Automatic stock tracking — decremented after each confirmed intake
- Low stock alerts (fewer than 3 days remaining)

### 🔔 Notifications & Alerts
- Push reminders at scheduled times (Firebase FCM)
- Actions: **Take now** / **Snooze 15 min** / **Skip**
- Automatic alert to supervisor after 4 snoozes or if skipped
- Missed dose alert triggered 30 minutes after scheduled time

### 📊 Tracking & History
- Full intake history with actual vs. scheduled time
- Compliance score (adherence rate)
- Export options (PDF / CSV)

### 🆘 Safety
- Emergency location module
- Offline mode with automatic sync on reconnection
- Data encryption (HTTPS + Firebase Security Rules)

---

## 🏗️ Architecture

The app follows the **MVVM (Model-View-ViewModel)** pattern with a clean layered architecture:

```
┌─────────────────────────────────────┐
│         PRESENTATION LAYER          │
│   Senior Interface  │  Caregiver    │
│    (Simplified)     │  Interface    │
│         ViewModels + LiveData       │
├─────────────────────────────────────┤
│          BUSINESS LOGIC LAYER       │
│         UseCases / Repositories     │
│  Auth │ Medication │ User │ Relation│
├─────────────────────────────────────┤
│             DATA LAYER              │
│  Room (SQLite)   │    Firebase      │
│  Local cache     │  Firestore + FCM │
│  Offline mode    │  Authentication  │
└─────────────────────────────────────┘
```

**Synchronization strategy:**
1. Write locally → Room cache
2. Push to Firebase when connection is available
3. Periodic pull Firebase → Room
4. Conflict resolution: Last-Write-Wins (timestamp)

---

## 🛠️ Tech Stack

### Frontend
| Technology | Purpose |
|---|---|
| **Java** | Main development language |
| **XML** | UI layouts and resources |
| **Android Studio Hedgehog** | Development IDE |
| **Gradle** | Build system & dependency management |

### Backend & Cloud
| Technology | Purpose |
|---|---|
| **Firebase Authentication** | User account & session management |
| **Cloud Firestore** | Real-time NoSQL database |
| **Firebase Cloud Messaging** | Push notifications |
| **Firebase Storage** | Medication photo storage |
| **WorkManager** | Background tasks & local reminders |

### Data
| Technology | Purpose |
|---|---|
| **Room Persistence Library** | Local SQLite cache |
| **OpenFoodFacts API** | Auto-fetch medication info via barcode |

### Tools & Collaboration
| Tool | Purpose |
|---|---|
| **GitHub** | Version control & code review |
| **Figma** | UI/UX wireframes & prototypes |
| **Google Docs** | Collaborative documentation |
| **Discord / WhatsApp** | Team communication |

---

## 🎬 Demo

<video src="https://github.com/douae-ba/eldra/raw/main/doc/M%C3%A9dia1.mp4" controls width="100%"></video>
 
> ▶️ [Watch Demo 1 directly on GitHub](https://github.com/douae-ba/eldra/blob/main/doc/M%C3%A9dia1.mp4)
  
<video src="https://github.com/douae-ba/eldra/raw/main/doc/M%C3%A9dia2.mp4" controls width="100%"></video>
 
> ▶️ [Watch Demo 2 directly on GitHub](https://github.com/douae-ba/eldra/blob/main/doc/M%C3%A9dia2.mp4)
> 💡 If the videos don't play inline, click the links above to download and watch them, or browse them directly in the repository.

---

## 📄 Report

The full project report (conception, architecture, UML diagrams, UI screenshots) is available here:

📥 [View Report on GitHub](https://github.com/douae-ba/eldra/blob/main/doc/Rapport.pdf) &nbsp;|&nbsp; 📥 [Download Report (PDF)](https://github.com/douae-ba/eldra/raw/main/doc/Rapport.pdf)

---

## 🚀 Installation

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or later
- JDK 11 or higher
- An Android device (API 26+) or emulator
- A configured Firebase project

### Steps

1. **Clone the repository**
```bash
git clone https://github.com/douae-ba/eldra.git
cd eldra
```

2. **Configure Firebase**
   - Create a project on [Firebase Console](https://console.firebase.google.com)
   - Download the `google-services.json` file
   - Place it inside the `app/` directory

3. **Enable the required Firebase services**
   - Authentication (Email/Password)
   - Cloud Firestore
   - Firebase Cloud Messaging
   - Firebase Storage

4. **Open in Android Studio**
```bash
# Open the folder in Android Studio, then:
# Build > Sync Project with Gradle Files
```

5. **Run the app**
   - Select a device or emulator
   - Click **Run** ▶️

---

## 📁 Project Structure

```
com.eldra.app/
├── ui/
│   ├── auth/                  # Login, Registration, Role selection
│   ├── supervisor/            # Dashboard, Add medication, History, Reports
│   ├── supervised/            # Medication intake screen
│   └── common/                # MainActivity, Profile
├── data/
│   ├── model/                 # User, Medication, Schedule, MedicationTake
│   ├── repository/            # UserRepository, MedicationRepository, NotificationRepository
│   ├── local/                 # Room Database, DAOs, Entities
│   └── remote/                # FirebaseDataSource
├── service/
│   ├── NotificationService    # FCM notification handling
│   ├── MedicationWorker       # Background checks (WorkManager)
│   └── LocationService        # Emergency location
└── utils/
    ├── Constants, DateUtils, NotificationHelper
    └── EldaraApplication
```

---

## 👥 Team


| Member | Role |
|---|---|
| **Benachour Douae** | Development & UI/UX |
| **Ammi Aya** | Development & UI/UX |
| **Bouchikhi Doha** | Development & UI/UX |
| **Salhi El Mahdi** | Development & UI/UX |


---

## 📄 License

This project was developed for academic purposes. All rights reserved — ENSAO 2025–2026.

---

<div align="center">

*Made with ❤️ to improve the quality of life for elderly people*

</div>
