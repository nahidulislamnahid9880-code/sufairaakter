# Sufaira Akter (সুফাইরা আক্তার) — Android Voice AI Assistant

A complete native Android Voice AI Assistant (Kotlin + Jetpack Compose) with a secure Python FastAPI hybrid AI backend (OpenAI primary + Google Gemini automatic fallback).

## Project Structure

- **`app/`** — Complete Android Studio module (Kotlin, Jetpack Compose, Material 3, Room, DataStore, OkHttp, Navigation Compose, SpeechRecognizer `bn-BD`, TextToSpeech `bn-BD`).
- **`backend/`** — Complete Python FastAPI secure backend (`OpenAI` primary, `Gemini` fallback, Bearer authentication, rate limiting, Pydantic validation, `Dockerfile`, and `pytest` suite).
- **`render.yaml`** & **`railway.json`** — One-click cloud deployment blueprints (can be deployed directly from an Android phone browser with zero terminal commands).
- **`gradle/`**, **`build.gradle.kts`**, **`settings.gradle.kts`** — Gradle Kotlin DSL project configuration.

---

## 1. Zero-Terminal Cloud Deployment (Phone Browser / Render Free Tier)

If you do not have a computer, you can deploy the backend directly from your Android phone browser using **Render**:

1. Push/upload this project repository to your GitHub account (`render.yaml` is already included at the root).
2. Open [https://dashboard.render.com](https://dashboard.render.com) in Chrome on your phone.
3. Tap **New -> Blueprint** and select your GitHub repository.
4. Render will automatically detect `render.yaml` (`plan: free`, `backend/Dockerfile`, `/health` check) and ask you for:
   - `OPENAI_API_KEY`: Paste your OpenAI secret key.
   - `GEMINI_API_KEY`: Paste your Google Gemini secret key.
   - `SUFAIRA_CLIENT_TOKENS`: Leave untouched—Render automatically generates a strong random Bearer token for you.
5. Tap **Apply**. After deployment completes:
   - Copy your live HTTPS URL (e.g., `https://sufaira-akter-backend.onrender.com`).
   - Open Render **Environment** tab and copy the generated `SUFAIRA_CLIENT_TOKENS` value.
6. In the **Sufaira Akter** Android app, open **Settings (সেটিংস ও গোপনীয়তা)**, paste the HTTPS URL and Bearer token, and tap **সংযোগ পরীক্ষা**.

---

## 2. Local / Self-Hosted Backend Setup (For Developers)

```bash
cd backend
python -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cp .env.example .env
openssl rand -hex 32        # Use output for SUFAIRA_CLIENT_TOKENS in .env
uvicorn app.main:app --host 0.0.0.0 --port 8080
```

Run backend tests:
```bash
cd backend && pytest -v
```

> **Security Note:** API keys (`OPENAI_API_KEY`, `GEMINI_API_KEY`) must stay strictly inside backend environment variables. Never embed them in the Android app.

---

## 3. Android Studio Build Instructions

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk` (also copied to root `app-debug.apk`).

---

## 4. Android Permissions Used

- `RECORD_AUDIO` (Runtime, with in-app Bengali explanation) — Bengali voice recognition (`bn-BD`).
- `INTERNET` & `ACCESS_NETWORK_STATE` (Normal) — HTTPS communication with your FastAPI backend.
- `com.android.alarm.permission.SET_ALARM` (Normal) — Setting alarms and timers via the system Clock app.
- `WRITE_SETTINGS` (Optional special permission, opened on demand) — Display brightness settings access.
