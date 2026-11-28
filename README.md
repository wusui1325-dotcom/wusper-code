# Wusper Code

**Tablet-First Monochrome Android AI Agent Harness** (inspired by Codex & DeepSeek Harness).

Wusper Code is an open-source Android application built with **Kotlin + Jetpack Compose (Material 3)**, engineered primarily for Android tablets. Unlike plain chat wrappers, Wusper Code is a full autonomous **Agent Platform** equipped with a local Linux execution environment, streaming multi-tag protocol, interactive HTML `<ask>` cards, recursive `<subagent>` spawning, mid-run steering/injection, and external tool integrations.

---

## Core Highlights

- **Modern Monochrome Flat Streamlined UI**
  - Clean black-and-white flat tonal design with minimal borders/strokes and icons on every action item.
  - Supports **Light**, **Dark**, **AMOLED Pure Black**, and **System** modes, plus **custom main-screen background images** with opacity & scrim controls.
- **Tablet-First Push-Drawer & Floating Composer**
  - **Top-Left Menu Button** slides in a **~25% width left sidebar** that **pushes the main canvas to the right** (New Session, Tools Manager, freely scrollable private Conversation History, and Settings at the bottom).
  - **Bottom Floating Rounded-Rectangle Input Box** with **≥15% margins on both left and right** and bottom elevation:
    - Bottom-Left `+`: in-place upward popover for **Attach Media / Attach File / Add Source**.
    - Right of `+`: in-place upward popover for **Access Permission** (`一律審查` / `自動審查` / `工作區內全權` / `完全權限`).
    - Left of Send/Stop: in-place upward popover for **Model + Thinking Effort**, automatically querying the active provider's `/models` endpoint.
    - Bottom-Right **Send / Stop / Inject**: dynamically switches from **Stop** back to **Send (Inject)** whenever you type supplemental input while the agent is actively running.
- **Step-by-Step First-Run Onboarding**
  - Language (`繁體中文` / `简体中文` / `English`), BYOK + Provider Presets with live endpoint link preview (or custom URL), Workspace Mode (App Private Directory vs Device Storage Folder), Default Permissions & Network Access, and Theme/Background.
- **Streaming Multi-Tag Agent Protocol**
  - Real-time SSE streaming (OpenAI-compatible & Anthropic APIs, including `reasoning_content`).
  - Supported XML-style tags:
    - `<thinking>...</thinking>` — collapsed by default, manually expandable.
    - `<working>...</working>` — collapsed by default, manually expandable.
    - `<reply>...</reply>` — normal Markdown output (allowed mid-task while continuing).
    - `<run>...</run>` — local Linux shell execution (workspace-jailed unless **Full Access**).
    - `<subagent>...</subagent>` — spawns an isolated child subagent and feeds its result back.
    - `<ask>...</ask>` — renders rich interactive **HTML/CSS/JS** in a sandboxed WebView (`WusperBridge.submit(...)`) and returns user interaction to the agent.
    - `<read>`, `<write>`, `<edit>`, `<fetch>`, `<tool>` — fast structured workspace, network, and external tool ops.
    - `<done>...</done>` — terminates the autonomous loop; inner content is discarded and never shown.
- **Tools Manager & Extensive Settings**
  - Connect **Google Drive**, **GitHub**, **Web Search**, or **Custom HTTP / MCP** endpoints.
  - Two-pane tablet Settings covering Model/API, Agent Harness, Linux & Workspace, Appearance & Background, Language, Data/Privacy, and About.

## Build & CI

GitHub Actions automatically runs unit tests and builds a debug APK on every push to `main`. Download the latest APK from the **Actions → Android CI Build → Artifacts (`WusperCode-debug-apk`)** tab, or build locally with Android Studio / Gradle 8.9 + JDK 17:

```bash
gradle testDebugUnitTest assembleDebug
```

## License

MIT License — see [LICENSE](LICENSE).
