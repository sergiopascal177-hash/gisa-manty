# AFree Auto Like Lite

Lightweight, orange-and-black native Android utility with a draggable floating control panel and user-confirmed Accessibility helper for AFree.

## Key Features
- **Floating Control Panel** (`AFREE AUTO LIKE LITE`, `START`, `STOP`, `COMPLETED LIKES: N`, `STATUS: ...`, `CONFIRM LIKE`, and manual `SCROLL NEXT`) displayed only when AFree is in the foreground and Overlay permission is granted.
- **User-Confirmed Actions**: Every Like requires explicit user confirmation (`CONFIRM LIKE`). No automated mass engagement, no credential/password reading, and automatic pause on CAPTCHA or security prompts.
- **Duplicate Like Guard**: In-memory SHA-256 video fingerprinting prevents repeatedly liking the same video.
- **Low-End Optimization**: Native `WindowManager` View overlay (no secondary Compose runtime in the overlay), event-driven Accessibility callbacks (`notificationTimeout=150ms`), zero continuous polling, and zero ads.

## How to Download the APK via GitHub Actions
1. Push this repository to GitHub (or open the **Actions** tab if already pushed).
2. Open the **Build Android Debug APK** workflow (or click **Run workflow** manually via `workflow_dispatch`).
3. Wait for the `build-apk` job to complete.
4. Scroll to the **Artifacts** section at the bottom of the workflow run summary and download **`afree-auto-like-lite-debug-apk`**.
5. Extract the ZIP to get `app-debug.apk`, transfer it to your Android device (Android 7.0+ / Android 13), and install it.

## Local Build & Verification
```bash
./gradlew :app:testDebugUnitTest
./gradlew assembleDebug
```
The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
