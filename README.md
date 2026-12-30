# PennyTracker

[![CI](https://github.com/voidholic/pennytracker/actions/workflows/ci.yml/badge.svg)](https://github.com/voidholic/pennytracker/actions/workflows/ci.yml)

Android app for tracking personal finances: income, expenses, monthly budgets and savings goals. It works fully offline and keeps all data on the device in SQLite.

> The app's interface is in Spanish.

| Login | Dashboard | Statistics | Budgets |
|---|---|---|---|
| <img src="docs/screenshots/login.png" width="200" alt="Login screen"> | <img src="docs/screenshots/dashboard.png" width="200" alt="Dashboard with balance and recent transactions"> | <img src="docs/screenshots/statistics.png" width="200" alt="Monthly statistics with charts"> | <img src="docs/screenshots/budgets.png" width="200" alt="Savings goal and category budgets"> |

*Screenshots use made-up sample data.*

An early UI prototype is available at [pennytrackereb.netlify.app](https://pennytrackereb.netlify.app).

## Features

- **Accounts:** local registration and login, with a session that survives app restarts.
- **Transactions:** record and edit income and expenses with a category, date and description.
- **Dashboard:** total balance and the ten most recent transactions.
- **Statistics:** donut, bar and line charts, filtered by week, month or year.
- **Budgets:** a monthly limit per category, with a warning before saving an expense that exceeds it.
- **Savings goals:** progress towards each target, measured against the current balance.
- **Categories:** create, edit and delete categories, each with an emoji.

## Download

Get `app-debug.apk` from the [latest release](https://github.com/voidholic/pennytracker/releases/latest) and open it on a device with Android 8.0 or later. Android will ask you to allow installs from unknown sources. It is a debug build, meant for trying the app out.

## Architecture

```
Activities  ──►  DAOs  ──►  DatabaseHelper (SQLiteOpenHelper)  ──►  SQLite
    │              │
    │              └──►  Models
    └──►  SessionManager (SharedPreferences)
```

| Package | Contents |
|---|---|
| `activities` | One Activity per screen: Login, Register, Dashboard, Statistics, Budgets, Settings |
| `database` | `DatabaseHelper` (schema and migrations) and one DAO per model |
| `models` | `Usuario` (user), `Transaccion` (transaction), `Categoria` (category), `Objetivo` (goal), `Presupuesto` (budget) |
| `utils` | `SessionManager`, `PasswordHasher`, `DatePeriod` |

**Password storage.** Passwords are hashed with PBKDF2-HMAC-SHA256, using 500,000 iterations and a random salt per user. PBKDF2 is implemented on top of `Mac`, which is native on Android and about 1.75 times faster than the platform's Java-based `SecretKeyFactory`; tests check it against the RFC 7914 vectors and `SecretKeyFactory` itself. Accounts created by older versions, which stored plain text, are migrated on their next successful login. Android backups are disabled so the database stays on the device.

**Why 500,000 iterations.** OWASP recommends 600,000 for this algorithm. On an idle API 37 emulator that took 1.04 to 1.15 s per login, and 500,000 took 0.91 to 0.94 s, so the count was lowered to keep the wait under a second. When the host machine slowed down, both ran about 1.4 times slower. Each hash stores its own count, so older hashes keep working and the count can be raised later.

## Tech stack

- Java 11, Android SDK 36 (min SDK 26)
- SQLite through `SQLiteOpenHelper`
- Material Components, ConstraintLayout and XML layouts
- [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart)
- JUnit 4 and Espresso
- Gradle (Kotlin DSL) and GitHub Actions

## Build and test

You need JDK 17 or later and the Android SDK (platform 36). Set `ANDROID_HOME`, or open the project in Android Studio.

```bash
git clone https://github.com/voidholic/pennytracker.git
cd pennytracker

./gradlew assembleDebug               # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest           # unit tests
./gradlew connectedDebugAndroidTest   # device tests (needs an emulator or phone)
```

To measure password hashing on an idle device, install both debug APKs and run:

```bash
./gradlew installDebug installDebugAndroidTest
adb shell am instrument -w -r -e benchmark true \
  -e class com.pennytracker.utils.PasswordHasherBenchmark \
  com.pennytracker.test/androidx.test.runner.AndroidJUnitRunner
```

On Windows, use `gradlew.bat`. Gradle runs on Java 21 and downloads it if it is not installed.

## Known limitations

- The database is not encrypted; it relies on Android's app sandbox.
- UI text is written directly in the layouts, so the app is not ready for translation.

## Author

Built by Efraín Brito as a course project for Programming III (PUCE, 2026). The fixes in v1.0.0 (password hashing, date handling, budget editing, system bar insets, login progress) were written with Claude Code as a coding assistant.
