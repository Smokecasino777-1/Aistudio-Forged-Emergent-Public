# AiForge Studio (`app.emergent.fierceforgeios2c75fc60`) — v1.0.31

**AiForge Studio** is a multi-modal AI creation studio and 4K 60/120fps WebGL/Three.js workspace built with **Android (Kotlin + Jetpack Compose)**, a **60fps GPU-Instanced Desktop & Laptop Web Dashboard (`web/index.html`)**, a **FastAPI + Grok Bidirectional WebSocket Tunnel (`web/fastapi_grok_ws_server.py`)**, **Firebase AI Logic (`Firebase.ai`)**, **Cloud Firestore**, **Room SQLite**, and **Google Play Billing**.

Repository: [`https://github.com/Smokecasino777-1/Aistudio-Forged-Emergent-Public`](https://github.com/Smokecasino777-1/Aistudio-Forged-Emergent-Public)

---

## Table of Contents

1. [System Architecture & Core Capabilities](#1-system-architecture--core-capabilities)
2. [Front-Line Free-Tier AI Bot Waterfall & Fireworks Failover](#2-front-line-free-tier-ai-bot-waterfall--fireworks-failover)
3. [Subscription Tiers & 11 Spark Token Packages (Billing Parity)](#3-subscription-tiers--11-spark-token-packages-billing-parity)
4. [Performance & 60fps GPU-Instanced Rendering Architecture](#4-performance--60fps-gpu-instanced-rendering-architecture)
5. [Setup, Build, Test & Deployment Guide](#5-setup-build-test--deployment-guide)
6. [Zero-Key Host Vault Security Model](#6-zero-key-host-vault-security-model)

---

## 1. System Architecture & Core Capabilities

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                     AiForge Studio Multi-Platform Runtime                    │
│                                                                              │
│  ┌───────────────────────────────┐        ┌───────────────────────────────┐  │
│  │ Android App (Jetpack Compose) │◄──────►│ Desktop/Laptop Web (60FPS 4K) │  │
│  │ • Create Studio & Video Editor│  Sync  │ • WebGL2 Instanced Background │  │
│  │ • 3D STL CAD & Starship Scene │        │ • rAF SubscriptionController  │  │
│  │ • App Performance Debugger    │        │ • Showcase CSS Transitions    │  │
│  └───────────────┬───────────────┘        └───────────────┬───────────────┘  │
│                  │                                        │                  │
│                  ▼                                        ▼                  │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │       Front-Line Free-Tier Bot Waterfall & FastAPI WS Tunnel           │  │
│  │  [1. Gemini 3.8 Flash] → [2. Ollama Cloud/Local] → [3. HF Free Bucket] │  │
│  │  → [4. Grok FastAPI WS] ══(Quota Exhausted)══► [Fireworks AI Failover] │  │
│  └───────────────────────────────┬────────────────────────────────────────┘  │
│                                  ▼                                           │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │         Persistence & Billing Layer (Firestore + Room + Play)          │  │
│  │  • Cloud Firestore + Google Sign-In (Jetpack CredentialManager)        │  │
│  │  • Local Room Database (Creations, 30s Autosave, Search History)       │  │
│  │  • 4 Subscription Plans + 11 Non-Expiring Spark Token Packages         │  │
│  └────────────────────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────────────┘
```

### Multi-Modal Creative Modes
- **Images**: Hyper-resolution image generation and editing (`gemini-nano-banana-2.1` / `FLUX.1-schnell`) with zero-permission Android Photo Picker (`PickVisualMedia`) reference input.
- **Videos (Up to 30s Initial + Repeatable Extensions)**:
  - Initial generation up to **30 seconds** (`5s`, `15s`, `30s`) with `16:9` and `9:16` aspect ratios (`gemini-omni-1.2-flash` / `Wan2.2-TI2V-5B`).
  - **Full Video Editor**: Supports `AI Fix (Inpaint)`, `AI Recreate`, `AI Enhance 4K HDR`, and repeatable timeline extensions (`+5s`, `+15s`, `+30s`) with progressive multi-clip GPU credit scaling.
- **3D Models (STL / GLTF)**: Procedural and AI-assisted 3D mesh synthesis with an interactive Three.js PBR CAD viewer and ASCII/binary STL export.
- **Music (`Lyria 3`)**: Real-time neural music synthesis (`lyria-3-clip-preview` and `lyria-3-pro`) with customizable genre, mood, BPM tempo, and duration.
- **Avatars**: Styled avatar synthesis (`Cyberpunk`, `Anime`, `Realistic`, `Pixel Art`, `3D Render`).
- **Code AI & Forger Assistant**: Multi-role assistant (`gemini-3.8-pro`, `gemini-3.8-flash`, `gemini-3.1-flash-lite`) with Google Search grounding, live voice (`gemini-3.8-live-flash`), and speech transcription (`gemini-3.5-flash-transcribe`).

### Key Repository Modules
| Path | Responsibility |
| :--- | :--- |
| `app/src/main/java/com/example/create/` | **Create Studio (`CreateScreen.kt`)** with `animateContentSize` layout transitions and `AnimatedVisibility` (fade + slide + scale) on the `'Latest Asset Showcase'` container (`latest_asset_showcase_container`). |
| `app/src/main/java/com/example/ai/` | **AI Routing & Engines**: `AiProviderConfigurationService.kt` (Waterfall & Fireworks failover), `GeminiForgeEngine.kt`, `LyriaLiveMusicEngine.kt`, `InteractionsVideoClient.kt`, `FalAiImageGeneratorScreen.kt`. |
| `app/src/main/java/com/example/billing/` | **Google Play Billing & Pricing**: `GooglePlayBillingService.kt`, `TokenPricingEngine.kt`, `PreFlightCreditConfirmationDialog.kt`. |
| `app/src/main/java/com/example/data/` | **Persistence & Quotas**: `AllowanceManager.kt`, `UsageGuard.kt`, `FirestoreSyncManager.kt`, and Room SQLite (`CreationDatabase.kt`). |
| `app/src/main/java/com/example/ui/components/` | **4K UI & WebGL Components**: `CanvasBackground.kt` (instanced `FloatArray` planet & star particle renderer), `Web3dCadAndVideoWebView.kt`, `AllIntegrationsAndPerformanceHub.kt`, `AppDebuggerSheet.kt`. |
| `app/src/main/assets/index.html` & `/index.html` | **Three.js Interstellar Spaceship Scene**: GPU-instanced star twinkle shader (`THREE.InstancedBufferGeometry`), background solar system traversal (`20s`, `35s`, `60s` intervals) with gas giant rings & orbiting moons, and developer console (`clear` command). |
| `web/index.html` & `app/src/main/assets/desktop_web_app.html` | **60fps Desktop & Laptop Web Workspace**: WebGL2 GPU-instanced `CanvasBackground` (`gl.drawArraysInstanced`), `requestAnimationFrame`-batched `SubscriptionController`, video decoder memory manager, and CSS showcase transitions on `'generation_complete'`. |
| `web/fastapi_grok_ws_server.py` | **FastAPI + Grok WebSocket Tunnel Server**: `/ws/tunnel`, `/api/v1/route`, `/api/v1/ollama/chat`, `/api/v1/health`, and server-side Front-Line Bot Waterfall. |

---

## 2. Front-Line Free-Tier AI Bot Waterfall & Fireworks Failover

All AI requests route through the **Front-Line Free-Tier Bot Waterfall** first before engaging paid failover:

| Priority | Bot ID | Provider | Default Model(s) | Rolling Hourly Quota |
| :---: | :--- | :--- | :--- | :---: |
| **1** | `bot_gemini_free` | `GEMINI_FREE` | `gemini-3.8-flash` | 50 req / hr |
| **2** | `bot_ollama_cloud` | `OLLAMA_CLOUD` | `gemma4:31b` | 100 req / hr |
| **3** | `bot_ollama_free` | `OLLAMA_FREE` | `llama3.3:latest` | 100 req / hr |
| **4** | `bot_hf_bucket_free` | `HUGGINGFACE_FREE_BUCKET` | `Qwen/Qwen2.5-72B-Instruct` + `Wan2.2-TI2V-5B` + `FLUX.1-schnell` | 40 req / hr |
| **5** | `bot_grok_fastapi` | `GROK_FASTAPI` | `grok-3-mini-fast` | 30 req / hr |
| **Failover** | `fireworks_deepseek_v3_failover` | `FIREWORKS_AI` | `accounts/fireworks/models/deepseek-v3` | Automatic when Priority 1–5 reach `0` |

- **Automatic Recovery**: When the 1-hour rolling cooldown window expires (or when renewed manually via the App Debugger / Web Console), traffic automatically switches back from Fireworks AI to the Front-Line Free-Tier Bots.

---

## 3. Subscription Tiers & 11 Spark Token Packages (Billing Parity)

Subscription plans and non-expiring Spark Token packs are synchronized across **Android Google Play Billing (`GooglePlayBillingService.kt`)**, **Cloud Firestore**, and the **Web Dashboard (`SubscriptionController`)**:

### Monthly & Yearly Subscription Tiers (4 Plans)
| Plan ID | Tier Name | Monthly Price | Monthly Credits | Yearly Bonus Credits | Credit Discount |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `plan_free` | **Free Starter** | `$0.00` | 5 CR | 0 CR | 0% |
| `plan_pro_9_99` | **Pro Plus** | `$9.99 / mo` | 100 CR | +250 CR | 10% |
| `plan_creator_pro_49_99` | **Creator Pro** | `$49.99 / mo` | 800 CR | +1,500 CR | 20% |
| `plan_enterprise_199_99` | **Enterprise Sovereign** | `$199.99 / mo` | 5,000 CR | +8,000 CR | 25% |

### Pay-As-You-Go Spark Token Packs (11 Non-Expiring Android SKUs)
- `tokens_50` (+50 Sparks — `$2.99`)
- `tokens_100` (+100 Sparks — `$5.00`)
- `tokens_200` (+200 Sparks — `$9.99`)
- `tokens_300` (+300 Sparks — `$14.99`)
- `tokens_450` (+450 Sparks — `$20.00`)
- `tokens_700` (+700 Sparks — `$29.99`)
- `tokens_1000` (+1,000 Sparks — `$39.99`)
- `tokens_2000` (+2,000 Sparks — `$74.99`)
- `tokens_3000` (+3,000 Sparks — `$99.99`)
- `tokens_7500` (+7,500 Sparks — `$224.99`)
- `tokens_20000` (+20,000 Sparks — `$500.00`)

---

## 4. Performance & 60fps GPU-Instanced Rendering Architecture

1. **WebGL2 GPU-Instanced `CanvasBackground` (`web/index.html` & `desktop_web_app.html`)**:
   - Uses a single `gl.drawArraysInstanced` call per frame to render **24 planet particles** (with atmospheric limb glow and orbital rings) and **196 star particles**.
   - Clamps `devicePixelRatio` to `1.5` (`powerPreference: 'low-power'`) to sustain a locked **60fps** on integrated laptop GPUs.
2. **Android Compose `CanvasBackground` (`CanvasBackground.kt`)**:
   - Uses a pre-allocated packed `FloatArray` instanced attribute buffer promoted to `CompositingStrategy.Offscreen` with zero per-frame allocations.
3. **60fps `SubscriptionController` & Video Decoder Memory Management**:
   - Caches DOM nodes (`domCache`), batches UI mutations inside `requestAnimationFrame` (`scheduleUIUpdate`), debounces `localStorage` persistence via `requestIdleCallback`, syncs across tabs via `BroadcastChannel('aiforge_subscription_sync')`, and reuses a single pooled `<iframe>` for Android deep-linking.
   - `releaseActiveMediaMemory()` explicitly pauses `<video>`/`<audio>` elements, strips `src`, calls `.load()` to free hardware video decoder buffers, and uses `IntersectionObserver` to auto-pause offscreen media.
4. **`'Latest Asset Showcase'` Animations**:
   - **Web**: Smooth `cubic-bezier(0.22, 1, 0.36, 1)` CSS transition on `opacity` and `transform: translateY(...) scale(...)` triggered upon receiving `'generation_complete'` from Socket.io or the FastAPI WebSocket tunnel.
   - **Android (`CreateScreen.kt`)**: `Modifier.animateContentSize` on the Create Studio card paired with `AnimatedVisibility` (`fadeIn` + `slideInVertically` + `scaleIn`) on `latest_asset_showcase_container`.

---

## 5. Setup, Build, Test & Deployment Guide

### Prerequisites
- **JDK 17+** and **Android SDK (Compile SDK 36, Min SDK 24)**
- **Gradle** (configured in workspace)
- **Python 3.10+** (optional, for running the standalone FastAPI WebSocket Tunnel server)

### 1. Environment Configuration
Copy `.env.example` to `.env` (or configure secrets in the **AI Studio Secrets Panel**):
```bash
cp .env.example .env
```
Supported optional host keys in `.env`:
- `GEMINI_API_KEY` / `GEMINI_STUDIO_API_KEY`
- `OLLAMA_API_KEY` / `OLLAMA_ENDPOINT`
- `GROK_XAI_API_KEY`
- `HUGGINGFACE_FREE_BUCKET_TOKEN`
- `FIREWORKS_API_KEY`
- `SUPABASE_URL` / `SUPABASE_ANON_KEY`
- `BACKEND_URL`

### 2. Build the Android APK / AAB
```bash
# Compile Debug APK
gradle assembleDebug

# Build Release Android App Bundle (AAB) for Google Play Console (v1.0.31 / versionCode 157)
gradle bundleRelease
```

### 3. Run the Unit & Robolectric Test Suite (49 Tests)
```bash
gradle :app:testDebugUnitTest --console=plain
```

### 4. Run the FastAPI WebSocket Tunnel & Desktop/Laptop Web Dashboard
```bash
pip install fastapi uvicorn pydantic ollama
uvicorn web.fastapi_grok_ws_server:app --host 0.0.0.0 --port 8000 --reload
```
Then open `http://localhost:8000` in any desktop or laptop browser (or open the **`4c. Web Console 60FPS`** tab inside the Android app's Create Studio Integration Hub).

---

## 6. Zero-Key Host Vault Security Model

- **No Hardcoded Secrets**: API keys and credentials are never hardcoded in Kotlin, HTML, or Python source files and are never exposed in client WebSocket payloads (`keys_exposed: false`).
- **Firestore & Storage Rules**: Enforced via `firestore.rules` and `storage.rules` with local emulator validation in `firestore.test.js`.
- **Google Play Creator Program & Policy Compliance**: Uses zero-permission `ActivityResultContracts.PickVisualMedia` for media selection and least-privilege manifest declarations.
