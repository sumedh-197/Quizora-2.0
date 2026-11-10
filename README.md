# Quizora 2.0 — Online Examination & Assessment Management System

[![Build Android APK](https://github.com/sumedhp197/quizora/actions/workflows/android.yml/badge.svg)](https://github.com/sumedhp197/quizora/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android_24+-brightgreen.svg)](https://developer.android.com)
[![Web Portal: React 18](https://img.shields.io/badge/Web_Portal-React_18_%2B_Vite-61dafb.svg)](https://reactjs.org/)
[![Backend: PHP 8.x + MySQL](https://img.shields.io/badge/Backend-PHP_8.x_%2B_MySQL_8-8892bf.svg)](https://php.net/)

**Quizora 2.0** is an enterprise-grade examination and assessment management ecosystem designed for educational institutions, colleges, and training academies. It provides a native Android app for secure test taking, a web portal for administration and student access, and a server-authoritative PHP REST API with MySQL.

---

## 🏗️ Repository Architecture

```
quizora/
├── app/                       # Native Android Application (Kotlin, Gradle, Material 3)
│   ├── src/main/java/         # Android Activities, Adapters, Network Models
│   ├── src/main/res/          # Layout XML, Drawables, Values
│   ├── build.gradle.kts       # Android App Gradle configuration
│   └── google-services.json   # Firebase Client Config (Cloud Messaging)
├── website/                   # Web Portal (React 18, Vite, Tailwind CSS, Lucide Icons)
│   ├── src/                   # Student & Administrator SPA Portals
│   ├── public/                # Static assets & SPA routing rules
│   └── package.json           # Frontend scripts and dependencies
├── backend/                   # REST API Engine (PHP 8.x, MySQL 8.x, PDO)
│   ├── api/                   # REST endpoints (auth, student, admin, attempts, results)
│   ├── config/                # PDO Database connection, mailer, constants
│   ├── middleware/            # Bearer token auth, role guards (STUDENT, ADMIN)
│   ├── helpers/               # Server-side scoring engine, validators, audit logger
│   └── sql/                   # Full database schema and migration scripts
├── .github/workflows/         # GitHub Actions CI/CD workflows
│   └── android.yml            # Automated Android APK compilation & artifact upload
├── schema.sql                 # Master database schema reference
├── API_CONTRACT.md            # Detailed REST API specification and endpoints
└── SECURITY_AUDIT.md          # Security audit register and verification logs
```

---

## ✨ Core Features

### 📱 Android Application (`com.quizora.app`)
- **Single-Device Enforcement**: Active sessions tied to device signature; concurrent logins automatically revoked.
- **Synchronized Exam Timer**: Server-authoritative countdown preventing client device clock manipulation.
- **Autosave Engine**: Instant answer synchronization on option selection (`/api/attempts/save_answer.php`).
- **Support Inbox & Helpdesk**: Ticket submission with multi-image screenshot upload.
- **Push Notifications**: Firebase Cloud Messaging (FCM) integration for real-time exam announcements.

### 💻 Web Portal (`website/`)
- **Institution Landing Page**: Public information, features, compliance, and direct APK download.
- **Admin Console**:
  - Live analytics dashboard (active tests, total students, pending registrations).
  - Student approval queue with verification controls.
  - Class and batch management, student groups, and academic promotions.
  - Test authoring (`SINGLE_MCQ`, `MULTI_MCQ`, `TRUE_FALSE`), assignment controls, and question banks.
  - Secure score release management (withhold/publish results to students).
  - Support helpdesk ticket triage and feedback review.
- **Student Portal**:
  - Dashboard with enrolled tests and average accuracy.
  - Test-taking interface with question palette navigator.
  - Detailed result scorecards and performance breakdowns.
  - Ticket management and class transfer requests.

### 🛡️ Backend & Security (`backend/`)
- **Server-Authoritative Evaluation**: Question answer keys never sent to the client until released by faculty.
- **Cryptographic Security**: Bearer tokens hashed with SHA-256; passwords hashed via Bcrypt (cost 12); 6-digit OTPs hashed with expiration limits.
- **Zero Pass/Fail**: Continuous percentage, accuracy, and marks evaluation.

---

## 🚀 Getting Started

### 1. Prerequisites
- **Git**
- **Node.js** 18+ & **npm**
- **Java Development Kit (JDK)** 17 or 21
- **Android Studio** (for Android development)
- **PHP** 8.1+ & **MySQL** 8.0+ / MariaDB (for backend API)

---

### 2. Android App Setup

1. Open the project in **Android Studio**:
   ```bash
   # Open the root directory or app module
   ```
2. Build via command line:
   ```bash
   ./gradlew assembleDebug
   # Or on Windows:
   gradlew.bat assembleDebug
   ```
3. The generated APK will be at:
   `app/build/outputs/apk/debug/app-debug.apk`

---

### 3. Web Portal Setup

1. Install dependencies:
   ```bash
   npm --prefix website install
   ```
2. Start the local development server:
   ```bash
   npm run dev
   # Website runs on http://localhost:3000
   ```
3. Build for production:
   ```bash
   npm run build
   # Output directory: website/dist/
   ```

---

### 4. Backend API Setup

1. Import the MySQL database schema:
   ```bash
   mysql -u <username> -p <database_name> < backend/sql/quizora_db_complete.sql
   ```
2. Configure database credentials in `backend/config/database.php` or set environment variables:
   - `DB_HOST`: Database host (e.g., `localhost`)
   - `DB_NAME`: Database name (e.g., `quizora_db`)
   - `DB_USER`: Database username
   - `DB_PASS`: Database password
   - `DB_PORT`: Database port (default: `3306`)
3. Serve with PHP built-in server or Apache/Nginx:
   ```bash
   cd backend
   php -S 0.0.0.0:8000
   ```

---

## 🔄 GitHub Actions CI/CD

An automated workflow (`.github/workflows/android.yml`) runs on every push to `main` and on manual dispatch:
- Sets up JDK 17 and Gradle 8.13.
- Builds the Android debug APK (`assembleDebug`).
- Uploads the compiled APK as a downloadable GitHub Action artifact (`Quiz-System-APK`).

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
