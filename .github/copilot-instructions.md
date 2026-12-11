# GitHub Copilot Instructions — AiForge Studio (`com.aistudio.aiforge.vxpt`)

Use this guide whenever answering questions, generating code, refactoring, or debugging inside the `AiForge-Studio/com.-aistudio.aiforge.vxpt` repository.

## 1. Project Overview
- **Application Name**: AiForge Studio (`com.aistudio.aiforge.vxpt`)
- **Current Version**: `versionName = "15.0"`, `versionCode = 15` (`app/build.gradle.kts`)
- **Primary Stack**:
  - **Android App (`app/`)**: Kotlin, Jetpack Compose (Material 3), Firebase AI Logic (`Firebase.ai`), Cloud Firestore, Firebase Auth (Google Sign-In via Jetpack `CredentialManager`), Room SQLite (KSP), DataStore, Coil, Vico Charts, Media3/ExoPlayer, CameraX, and Google Play Billing.
  - **3D & Web Dashboards (`index.html`, `app/src/main/assets/index.html`, `web/index.html`, `app/src/main/assets/desktop_web_app.html`)**:
    - `index.html` & `app/src/main/assets/index.html`: Three.js Interstellar Spaceship scene with GPU-instanced star twinkle shader (`THREE.InstancedBufferGeometry`), realistic solar system traversal intervals (`20s`, `35s`, `60s`) with gas giant rings and moons, and `#dev-cmd-input` (`clear` command).
    - `web/index.html` & `app/src/main/assets/desktop_web_app.html`: 60fps Desktop & Laptop Web Workspace featuring a WebGL2 GPU-instanced `CanvasBackground` (`gl.drawArraysInstanced` rendering 24 planet particles + 196 star particles in 1 draw call), `requestAnimationFrame`-batched `SubscriptionController`, explicit `<video>` decoder memory cleanup (`releaseActiveMediaMemory`), and smooth CSS opacity/scale transitions on `'generation_complete'`.
  - **Backend Tunnel (`web/fastapi_grok_ws_server.py`)**: FastAPI server providing `/ws/tunnel`, `/api/v1/route`, `/api/v1/ollama/chat`, and `/api/v1/health` with the Front-Line Free-Tier Bot Waterfall and automatic Fireworks AI failover.

## 2. Core Architectural Rules & Guardrails
1. **Zero-Key Security**:
   - Never hardcode API keys or secrets in Kotlin, JavaScript/HTML, Python, or Gradle files.
   - Access Android secrets via `BuildConfig` (configured through `.env.example` / `.env` and the Secrets Gradle Plugin) and Python secrets via `os.environ`.
2. **Asset Synchronization**:
   - Whenever modifying `/web/index.html`, keep `/app/src/main/assets/desktop_web_app.html` in sync.
   - Whenever modifying `/index.html`, keep `/app/src/main/assets/index.html` in sync.
3. **UI & Animation Standards**:
   - Maintain the **4K Pitch-Black Neon Cyber Studio** aesthetic (`#000000` background with Neon Cyan `#00E5FF`, Neon Violet `#B829FF`, Neon Green `#00FF66`, Neon Orange `#FF6D00`, and Neon Red `#FF1744`).
   - Assign `Modifier.testTag("snake_case_tag")` to interactive Compose components so Robolectric tests can target them deterministically.
   - Preserve `Modifier.animateContentSize` on the Create Studio containers and `AnimatedVisibility` (`fadeIn` + `slideInVertically` + `scaleIn`) on `latest_asset_showcase_container` in `CreateScreen.kt`.
4. **Signing & Build Configuration**:
   - Never modify `debug.keystore`, `debug.keystore.base64`, or the `signingConfigs` block in `app/build.gradle.kts`.
   - Always use `gradle <task>` (not `./gradlew`).

## 3. Verification & Testing Commands
- **Compile Debug APK**: `gradle assembleDebug`
- **Run Unit & Robolectric Tests (49 tests in `AiAllPositionsRobolectricTest` and `ExampleUnitTest`)**:
  ```bash
  gradle :app:testDebugUnitTest --console=plain
  ```
