# CredMitra — AI Credit Score & EMI Expert

Oolka-style Indian credit health app built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase Firestore**, **Google Sign-In (Credential Manager)**, and **Firebase AI Logic (Gemini)**.

## Direct APK Download

Download the latest APK directly from GitHub Releases:

> **[Download CredMitra-latest.apk](https://github.com/rajeevr550/CredMitra/releases/latest/download/CredMitra-latest.apk)**

*(Har baar `main` par push karne ke baad GitHub Actions automatic `CredMitra-latest.apk` build karke `latest` release par publish kar dega.)*

### GitHub Actions Secrets (Required Once)
Repo Settings → **Secrets and variables → Actions → New repository secret**:
1. **`GOOGLE_SERVICES_JSON`**: `app/google-services.json` file ka poora JSON content paste karein (AI Studio security ke liye ye file GitHub push me nahi bhejta; iske bina `default_web_client_id` generate nahi hota).
2. **`ANDROID_DEBUG_KEYSTORE_BASE64`** *(recommended for in-place updates)*: Apne keystore ka base64 (`base64 -w 0 debug.keystore`) daalein taaki har naya APK purani installed app ko hi update kare.

### In-Place App Update (Same Installed App Update)
To make sure downloading a newer APK **updates the already installed app** instead of installing a duplicate or showing *"App not installed"*:
1. **Never change `applicationId`**: Permanently pinned to `com.aistudio.credmitra.kxrqvn` in `app/build.gradle.kts`.
2. **Always increment `versionCode`**: Bump `versionCode` (e.g., `1` -> `2` -> `3`) before publishing each update.
3. **Keep the SAME signing keystore** via `ANDROID_DEBUG_KEYSTORE_BASE64` above.

## Features
- **Credit Score Dashboard (300–900)** — Animated arc gauge, target marker, utilization/debt KPIs, 6-month trend sparkline, and 5-factor breakdown.
- **Loans & Credit Cards Manager** — Add/edit/delete credit cards, personal/home/auto loans, BNPL, track due dates, one-tap **Mark Paid**, and live **Credit Score Simulator**.
- **Auto Error Scanner & Dispute Center** — Detects closed-but-active mismatches, overdue errors, unpaid micro-balances, duplicate entries; generates bureau-ready **CIBIL / Experian / Equifax / CRIF** dispute letters with copy/share and status tracking (`Draft` -> `Submitted` -> `Under Review` -> `Resolved`).
- **Multilingual AI Credit Expert** — Real-time streaming chat in **Hinglish**, **हिंदी (Hindi)**, and **English**, grounded in your actual credit accounts, plus a one-tap **90-Day Recovery Plan**.
- **Cloud Sync & Privacy** — Per-user isolated Firestore data behind Google Sign-In, masked PAN only (`XXXXX4821X`), and verified zero-trust security rules.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3, Adaptive `NavigationBar` / `NavigationRail`
- Firebase Auth (Credential Manager Google Sign-In), Cloud Firestore, Firebase App Check, Firebase AI Logic (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover)
- GitHub Actions CI/CD APK release pipeline (`.github/workflows/android-apk.yml`)
