# TriageRay (Android)

An Android clinical radiology triage workstation built with **Kotlin** and **Jetpack Compose (Material 3)**, rewritten from the original TriageRay web application.

## Features

- **Bilingual RTL/LTR Workspace**: Defaults to Arabic (`ar`, RTL layout with Cairo typography) with one-tap switching to English (`en`, LTR layout with Space Grotesk & DM Sans typography) persisted locally.
- **Clinical Intake & Study Queue**: Register patients (`patientCode`, `age`, `sex`, optional notes), pick chest X-ray images via the zero-permission Android Photo Picker, and manage prioritized triage queues (`High`, `Medium`, `Low`) with real-time wait timers, search, priority/status filters, and doctor assignment (`AH`, `SN`, `OK`).
- **Diagnostic X-Ray Viewer**: Interactive pinch/button zoom, brightness and contrast adjustments, color inversion, bounding-box/region highlight overlay (0–1000 normalized coordinates), and per-image analysis caching so secondary views do not overwrite the primary study report.
- **Additional Study Images & Validation**: Enforces patient/image metadata validation before attaching extra X-ray views to a study.
- **KPI Dashboard & Clinician Review**: Tracks AI Agreement Rate, False Negatives (preserving low-urgency or differing abnormal findings without fabricating false negatives), Average Triage Wait Time, and High-Priority Queue count, plus Confirm / Override / Undo actions and `.txt` report sharing via `FileProvider`.
- **Local Persistence**: Stores doctors, patients, studies, study images, and cached analyses locally using **Room** (`TriageDatabase`) and internal app storage (`filesDir/xrays/`).
- **Live Firebase AI Logic & App Check**: Uses `com.google.firebase:firebase-ai` (via Firebase BoM `35.2.0`) with App Check (`DebugAppCheckProviderFactory` in debug, `RecaptchaAppCheckProviderFactory` in release) for:
  - Multimodal chest X-ray structured JSON analysis (`gemini-4-hydrogen`)
  - Multi-turn **Clinical Radiology Assistant** chat with streaming, conversation history, active study context attachment, and role-specific system instructions across `gemini-4-hydrogen` (with `Tool.googleSearch()`), `gemini-4-carbon`, `gemini-4-neon`, and `gemini-3.1-flash-lite`
  - **Google Search Grounding** (`Tool.googleSearch()`) in both the assistant and one-tap clinical guideline lookup on X-ray reports, displaying live web citations and search queries.

## Build Requirements

- Android Gradle Plugin `9.1.1` (`compileSdk 36`, `targetSdk 36`, `minSdk 26`)
- Kotlin `2.2.10`, JDK `21`, Jetpack Compose BOM `2025.05.00`, Room `2.7.1`
