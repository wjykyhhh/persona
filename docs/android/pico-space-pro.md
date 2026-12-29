# PICO Space Pro Spatial Client (PICO OS 6)

Persona supports PICO Space Pro (PICO OS 6 / Android 16 / B3110) through two coordinated tracks that connect to the same hub (`docs/protocol/protocol.md`) and share the same product rules (`docs/SUPER_RULES.md`):

1. **Native Spatial APK (`android/spacepro`)**: Kotlin + Jetpack Spatial Compose (PICO Spatial BOM `6.3.4`), `compileSdk = 37` (for the Android App Functions library), `targetSdk = 35` (so PICO OS 6 behaviour changes are not opted in), `arm64-v8a`, 16 KB ELF page alignment (`0x4000`), layered 3D launcher icon (`PXRC-Package-R1001`), and `android/spacepro/vibelab.yaml` publishing config.
2. **WebSpatial React 2.0 (`web/`)**: Progressive spatial upgrade powered by `@webspatial/react-sdk@2.0.0` and `@webspatial/core-sdk@2.0.0` for PICO OS 6 Chromium M138 (`WebRouterActivity`), with zero static SDK weight on 2D browsers and automatic graceful fallback.

A separate prototype, the Persona Spatial Cockpit (`native/pico-spatial-cockpit/README.md`), explores directional alerts, 3D status orbs and gaze-plus-pinch approvals for people running several Agents. It has its own Gradle build and does not change `android/spacepro`.

## Product positioning and spatial UX

Both tracks preserve Persona's highest-priority product rules and follow PICO OS 6 spatial design guidelines (Cloud Crystal adaptive materials, ~1.75 m reading comfort, avoiding nested glass panels and hover noise):

- **Two primary destinations (Super Rule 3)**: **Assistant** (everyday personal SuperAgent chat in plain language) and **Agents** (multi-computer coding sessions and live terminals). Settings opens from the sidebar, never as a third primary tab.
- **Everyday-first Assistant (Super Rule 4)**: Assistant stays free of developer chrome; specialist controls (live terminal, detached agent window, remote desktop) appear in **Agents** and machine views.
- **Collapsed tool execution (Super Rule 2)**: Thinking steps, tool calls, and tool outputs fold into a single expandable summary row by default.
- **Immediate local feedback (Super Rule 5)**: The bubble shows Sending on tap and Processing on receipt. Queued and delivered messages have separate labels. Failed sends retain the draft, and a missing receipt is shown as unconfirmed.
- **Spatial ergonomics & calm Cloud Crystal craft**:
  - `>= 60 dp/px` interactive hit targets (`SpatialTokens.HitMin` / `--sp-hit-min`) and `>= 16 dp/px` spacing (`SpatialTokens.GapMin` / `--sp-gap-min`) for eye-gaze + pinch comfort at ~1.75 m.
  - `>= 24 dp/px` separation between destructive `Deny`/`Disconnect` and `Allow`/`Approve` (`SpatialTokens.DestructiveGap` / `--sp-destructive-gap`) so gaze-pinch errors cannot trigger accidental approvals.
  - Single-layer Cloud Crystal glass (`baseplate_visibility: "hidden"`), concentric corner radii (`28 dp/px` window outer − `12 dp/px` inset = `16 dp/px` card), `>= 17 sp/px` Medium+ body typography, max 1 primary filled CTA per panel, zero dual stacked headers, zero `autoFocus` virtual-keyboard ambush in headset mode, and 1-tap voice/approval quick-reply chips.
- **Multi-window spatial cockpit (`android/spacepro`)**:
  - **Main window (`persona_main_window`, `Form.Planar`)**: Assistant and Agents share a navigation rail. Choose a recent conversation to continue reading or writing in the main window. Session tools and connection settings open on demand.
  - **Agent inspector in the main window**: choosing an Agent opens `CockpitDetail` with its live terminal (`ScrollbackGrid`), chat, and pending approvals inside the cockpit's `Session` slot, without leaving the cockpit. The right-placed companion `Subwindow` (`SubwindowPlacement.Right`) is reserved for the Needs You reviewer.
  - **Floating Needs You capsule (`Toolbar`)**: Bottom Z-elevated segmented toolbar surfacing the actionable oldest-first **Needs You** queue (mirror cards and supervisor-held cards excluded) plus quick access to PICO OS 6 hooks.
  - **Detached Agent window (`persona_agent_window`, `Form.Planar`)**: Open a separate `WindowContainer` (960 × 680 dp) from the session details to keep its terminal or approvals visible.

### Capabilities extending beyond visionOS

Compared with `docs/apple/vision.md`, PICO OS 6 grants hardware and windowing hooks that `:spacepro` exposes directly:

| Capability | visionOS limitation (`docs/apple/vision.md`) | PICO Space Pro implementation |
| --- | --- | --- |
| Camera QR pairing | Third-party apps cannot access headset cameras for QR scanning | `android/spacepro/src/main/kotlin/persona/spacepro/pairing/QrPairingScanActivity.kt` uses the headset camera, where PICO OS exposes a camera to apps (supporting Space Pro macro focus), with ZXing decoding and `persona://pair?...` validation in `android/spacepro/src/main/kotlin/persona/spacepro/pairing/PairingInputParser.kt` |
| Floating remote screen | Sample-buffer PiP is unavailable on visionOS | Independent `WindowContainer` (`persona_remote_screen_window`, 1120 × 700 dp) in `android/spacepro/src/main/kotlin/persona/spacepro/ui/RemoteScreenWindow.kt` loading the hub's `/screen/<machine>` page (built and origin-checked in `android/spacepro/src/main/kotlin/persona/spacepro/remote/HubScreenPage.kt`, its TLS pin checked in `android/spacepro/src/main/kotlin/persona/spacepro/remote/HubTlsPin.kt`), with a page bridge and keysym mapper (`android/spacepro/src/main/kotlin/persona/spacepro/remote/ScreenPageEvents.kt`, `android/spacepro/src/main/kotlin/persona/spacepro/remote/ScreenKeysyms.kt`) for typing into the remote computer |
| System hooks & spatial orb | Limited to App Intents without a volumetric companion orb | `android/spacepro/src/main/kotlin/persona/spacepro/hooks/PicoOsHooks.kt` declares safe navigation and local-demo PICO OS 6 entry functions, reachable as intent actions and declared as Android App Functions for API 36+ (indexing on a PICO device unverified) (`android/spacepro/src/main/kotlin/persona/spacepro/hooks/PersonaAppFunctions.kt`; `persona.open_assistant`, `persona.open_agents`, `persona.review_needs_you`, `persona.open_agent_window`, `persona.open_remote_screen`, `persona.start_qr_pairing`, `persona.start_voice_input`, `persona.enter_demo`) and opens the volumetric `VoiceOrbVolumeWindow` (`Form.Volumetric`, 620 × 560 × 380 dp), which draws a 3D orb (`android/spacepro/src/main/kotlin/persona/spacepro/ui/VoiceOrbScene.kt`) |
| Offline Demo Mode | Available through shared demo hub | Local demo launched with `ACTION_ENTER_DEMO` or the demo App Function, powered by `android/core/demo`, showcasing Assistant, Agents, Needs You approvals, interactive demo terminal, and floating windows with zero hub setup |

## Working across windows (#43970)

For people continuing a conversation in a headset, the start screen explains how to connect and the empty Assistant
points to the New chat action and can reveal a hidden sidebar. Recent conversations precede computer sessions. The sidebar retains
the current chat and conversations needing attention outside its recent slice. A draft label does not expose its
contents. The transcript and editor share a readable center column when the window grows.

For people supervising Agents, a collapsed group keeps the sessions that need a reply visible. A session can have
several requests. The group describes sessions, while the row and Approvals tab use the same actionable request count
as Overview. Choosing a session through the Needs you filter opens Approvals if it has an actionable request.
Normal selection opens Chat. Answering a question or a screen prompt stages the choices in the current window.
Changing tabs or advancing to a different request keeps the unsent answer while the same request is still pending.
Review all questions and use Send to submit. A secret prompt stays on the computer.

- **Inspect work.** One disclosure groups intermediate narration and actions. Opening a saved fold requests just
  its original range. Long output is read in sections. Close it to cancel the read. Expansion belongs to the current
  window, server generation, session and history. A missing or changed range offers Retry.
- **Review from Overview.** The preview uses the same next request as the right-hand reviewer. An interruption
  suspends the old stream. Closing the review returns to the previous tab or shell only if the same target is still
  valid. Explicit navigation, a changed server or a reassigned pane cancels this return.
- **Choose a desk.** In Settings → Connection, expand **Spatial desk layouts**. Each miniature compares the current focus
  with the windows the preset can request from the connected computers. The current focus shows the active detached
  window known to the app. The operating system owns physical positions and may keep other windows open.
- **Review speech.** In the voice orb, Stop and Send occupy different targets. Check the recognized text and its
  destination before sending. Switching to another conversation cannot redirect an utterance. The orb cannot cancel
  a microphone owned by the inline editor.

## Connect a computer and open an Agent session

Connect the headset to your computer with ADB, start the Persona hub and run
`scripts/app/spacepro-auto-pair.sh --help` for the pairing options. A returning headset restores its saved connection. Open
**Agents** and choose a session on the connected computer to read its conversation. Start a new session to see the
runtimes available on that computer. To switch hubs or recover a connection, open **Settings → Connection**.
For hands-free input, grant microphone access when you open voice input.

## Desktop page in the headset

For people who use Persona on a computer and want the same screens in the headset, the main window opens the hub's own
web app (`DesktopWebPane.kt`). The page is never forked. The app adds only what a headset needs, so a hub update
brings its new screens along:

- **Pointing.** `spacepro-spatial.css` outlines the control a hand ray, controller or trackpad points at and enlarges
  icon-only buttons a little. A pinch outlines the control it presses. Control sizes stay the web app's touch sizes.
  Whether eye gaze reaches the page as hover is unverified on a headset.
- **Toolbar.** Voice, connection setup and, while an Agent session is open, **Open in new window**. QR pairing and the
  native view are in connection setup.
- **Files.** A file input opens the system document picker (`WebFilePickerActivity.kt`). Whether PICO OS ships one is
  unverified. Downloads are not handled yet.

Keep changes here to styles and native controls around the page. A change to a screen itself belongs in `web/`.

## Connecting through an SSH tunnel

A headset that cannot reach the hub's addresses (another network, no VPN) can go through an SSH server that can, the
same way the phone apps do (`docs/operations/network.md` "Connecting to hub through SSH (fallback when direct access
fails)"; #25397). **Settings › Connection › SSH tunnel** holds one route for the headset: host, port, user, tunnel target,
the pinned server key and **Always use SSH**.

- **Set it up before pairing** when the headset has no other way to the hub. Pairing first asks the link's addresses
  (they are the hub's own, so a headset on the hub's network never needs the tunnel), then, when none of them answered,
  redeems the code through the tunnel; with **Always use SSH** it goes through the tunnel first. A code that reached the
  hub is never sent again through the tunnel (it is used up), and an `adb reverse` link (`http://127.0.0.1`) never takes
  it. The hub is saved under the link's addresses and the ones it lists, never the tunnel's loopback port.
- **The live connection** passes the route to `OkHttpHubConnection` as its tunnel, so it picks its way in the phone's
  order (`HubWay`): direct first, the tunnel when no address answers (direct is asked again every 2 minutes), or the
  tunnel first with **Always use SSH**. While it goes through the tunnel, the connection, the hub's web pages and Remote
  Screen use `http://127.0.0.1:<port>`, which the WebViews accept as an explicit loopback tunnel.
- **Device key**: one Ed25519 key per headset, made the first time the section opens, its seed encrypted with Space
  Pro's Android Keystore key (`SpaceProTunnelStore`, beside `SecureHubStore`; the app allows no backups). The section shows
  the restricted line for the server (`restrict,port-forwarding,permitopen="<target>" ssh-ed25519 … persona-PICO-Space-Pro`)
  with a copy button. An unreadable key is reported, never replaced.
- **Server key**: **Test connection and save** signs in and opens one forward to the target; a server key not pinned yet,
  or another one, is shown for the user to confirm before anything is saved.
- The route and key stay when the hub is disconnected: they are how this headset reaches its hub, not part of a pairing.
  Deleting the tunnel leaves the server's `authorized_keys` line to the user.

The code is in `android/spacepro/src/main/kotlin/persona/spacepro/tunnel/`; the tunnels themselves are the phone's
(`android/core/hub/src/main/kotlin/persona/core/hub/tunnel/`). There is no local SOCKS5 proxy or in-app tunnel on Space Pro.

## Native module architecture (`android/spacepro`)

`:spacepro` reuses Persona's pure-Kotlin and shared core modules instead of duplicating protocol or domain rules:

- Reused modules: `android/core/contracts`, `android/core/domain`, `android/core/hub`, `android/core/demo`, `android/core/terminal`.
- Build wiring:
  - `android/settings.gradle.kts` registers the Volcengine Maven repository scoped strictly to `com.pico.*` artifacts and includes `:spacepro`.
  - `android/build-logic/convention/src/main/kotlin/persona.spatial.compose.gradle.kts` enables the Kotlin Compose compiler plugin without pulling upstream Jetpack Compose UI BOM artifacts.
  - `android/spacepro/build.gradle.kts` pins PICO Spatial BOM `6.3.4` (`com.pico.spatial:bom:6.3.4`), targets `compileSdk = 37` / `minSdk = 35` / `targetSdk = 35` / `arm64-v8a`, applies KSP for the `androidx.appfunctions` 1.0.0 compiler, sets `jniLibs.useLegacyPackaging = false` for 16 KB page alignment, and excludes upstream `androidx.compose.ui:{ui,ui-graphics,ui-text}` and `androidx.compose.foundation:foundation` per PICO Spatial SDK requirements.
  - `android/spacepro/src/main/AndroidManifest.xml` declares `pico.spatial.windowcontainer.id`, `pico.spatial.windowcontainer.style` (`1` Planar for the launch container; `Form.Volumetric` is configured in `android/spacepro/src/main/kotlin/persona/spacepro/Main.kt`), `pico.spatial.use_experimental_api = 1`, `android:extractNativeLibs="false"`, and `PXRC-Package-R1001` icon arrays (`icon.3d.list` and `icon.sdf.list`).
  - `android/spacepro/src/main/res/values/drawables_3d.xml` binds the 3-layer 1024 × 1024 PNG artwork (`icon_3d_layer_0.png`, `icon_3d_layer_1.png`, `icon_3d_layer_2.png`) and generated SDF maps (`icon_3d_sdf_0.png`, `icon_3d_sdf_1.png`, `icon_3d_sdf_2.png`), with `mipmap-xxxhdpi/ic_spatial_launcher.png` as the launcher icon.

## Code layout and Core UI governance

The contributor-facing map and the concise registration rules live in [`android/spacepro/CLAUDE.md`](../../android/spacepro/CLAUDE.md) (the repository's `AGENTS.md` is a symlink to it). The package root is `android/spacepro/src/main/kotlin/persona/spacepro/`.

| Package / file | Role |
| --- | --- |
| `Main.kt` | Spatial application and window bootstrap; declares the volumetric orb form. Protected name (`main`). |
| `platform/` | `LaunchActivity.kt` entry activity and `PersonaSpatialApplication.kt` application. |
| `ui/` | Compose windows, panes, workbenches and support components (governed hosts and relaxed surfaces below). |
| `state/` | `SpatialAppController` and the `*Coordinator` / projection / geometry layer; most business truth lives here. |
| `pairing/` | Camera QR scan activity, code parser and password login. |
| `photo/` | Capture activity, sizing/staging policies and `PhotoMessage`. |
| `remote/` | Hub `/screen/<machine>` WebView page, SPKI TLS pin, keysym and page-event bridges. |
| `tunnel/` | One SSH route and the Android-Keystore-backed tunnel store. |
| `hooks/` | PICO OS 6 intent hooks and Android App Functions dispatch. |
| `voice/` | Voice orb engine/state, IME bridge and permission activity. |
| `i18n/` | `SpatialLocale` language mapping. |
| `src/test/kotlin/...` | JVM unit/invariant tests (`SpacePro*Test`, plus `remote/` and `tunnel/`). |
| `tools/check_quick_switcher.py` | Local quick-switcher consistency helper. |
| `src/main/res/` | Drawables, layouts, XML and trilingual `values/` / `values-zh` / `values-ja` strings. |

### Temporary relaxation of the directory whitelist

The headset client is in a staged fast catch-up period. [`page-exemptions.json`](../../spec/ui-governance/page-exemptions.json) declares `page_root: "android/spacepro/"` (client `android`), so new controls inside the independent workbench bodies, secondary read-only panels, status and tool catalogs and UI support components are covered by the directory root instead of per-file page audits. The `ui/` surfaces that stay covered by the root are `SpatialKnowledgeWorkbench`, `SpatialUsageAndExtensionsWorkbenches`, `SpatialSessionFilesPane`, `SpatialMarkdown`, `SpatialThemeTokens`, `SpatialEntries` (the route/filter/prompt catalog), `SpatialConnectionStatus` and `AppFunctionsStatus` (read-only status), `SpatialImageCache`, `HubParityWebPane` (the web-parity content pane with atomic back/reload/open-settings chrome), `SshTunnelSection` (the SSH secondary settings body on the required pairing/connection path) and `VoiceOrbScene` (the 3D rendering); the whole `state/`, `pairing/`, `photo/`, `remote/`, `tunnel/`, `hooks/`, `voice/` and `i18n/` layers are also under the root. These retained files either are pure data/primitives/rendering, show read-only status, or contain only atomic operations (confirm/cancel/expand/copy/back/retry).

The relaxation is deliberately narrow at the core-window boundary and is meant to narrow as the surfaces stabilize. The root's explicit `exclude` list holds **22 sources**, all remaining under **Core UI Governance**:

- **The 11 `slots.json`-registered core window hosts** (all in `ui/`, client `android-spacepro`): `AgentSubwindowContent.kt`, `AgentsPane.kt`, `DetachedAgentWindow.kt`, `MainCockpitWindow.kt`, `OverviewGlanceWindow.kt`, `RemoteScreenWindow.kt`, `SpatialDictationBar.kt`, `SpatialQuickSwitcher.kt`, `SpatialSessionReviewCard.kt`, `SpatialWorkbenches.kt`, `VoiceOrbVolumeWindow.kt`.
- **The conversation/composer and top-level settings core surfaces**: `ui/AssistantPane.kt` (`ConversationPane` transcript plus the private `SessionComposer` and photo composer actions), `ui/SpatialSavedPromptsPalette.kt` (the composer footer entry and palette actions), and `ui/SettingsPane.kt` (the Connection/Hub/Language/About first-level category switcher mounted in `MainCockpitWindow.kt`'s `MainContentSlot.Settings`).
- **The optional-control builders supplied to registered Agent windows** under the builder-and-caller rule: `ui/SpatialAgentLifecycleUi.kt` and `ui/SpatialAgentModesUi.kt` (header actions and trays mounted by `AgentSubwindowContent.kt` and `DetachedAgentWindow.kt`) and `ui/SpatialPermissionAndItemsUi.kt` (the approval/permission/items controls mounted by `AgentSubwindowContent.kt`).
- **The five protected-name production sources** that match the shared shell/conversation/message/main rule: `Main.kt`, `photo/PhotoMessage.kt`, `state/SpatialMessageSendCoordinator.kt`, `state/SpatialStarredMessagesCoordinator.kt`, `ui/SpatialStarredMessagesUi.kt`.

Any future file under the root whose path contains `Chat`, `Conversation`, `Message`, `Timeline`, `Composer`, `Sidebar`, `Navigation`, `Shell`, `Root`, `Main` or `Index`, or that references a shared symbol such as `ChatView` or `MessageStream`, is protected automatically and is never covered by the root; it must be added to `exclude` with a rationale or registered as a slot host. A new optional-control builder mounted into one of the governed hosts or core panes is likewise excluded under the builder-and-caller rule. Resource files such as message-named vector drawables are not page sources and are not in the Kotlin `exclude` set.

### Registering a headset control

1. **Decide the surface.** A new user-visible control, entry, button, menu item or slot inside one of the 11 hosts, one of the six carved conversation/settings/builder files, or one of the five protected files is an optional Core entry and must be registered (a control builder mounted into a governed host is governed with its caller). Iterating inside a root-covered workbench body, read-only/atomic panel or pure `state/` logic does not require a slot record. Atomic confirm/cancel/close/expand/copy/back/retry/send/approve/pair operations stay outside optional-entry review.
2. **Register the slot.** In [`slots.json`](../../spec/ui-governance/slots.json) add to the `android-spacepro` client under the existing `spatial-navigation` or `spatial-tools` surface (or a new surface when the window role is genuinely new). Key the binding by the exact repository-relative host path and declare `containers` and/or `bindings` with stable IDs; the current records bind e.g. `MainCockpitWindow.kt` to `CockpitTitleBar` / `ContextPaneRow` / `OverviewWindowButton`, and `SpatialWorkbenches.kt` to `WorkbenchActionToolbar` / `WorkbenchFilterRow`.
3. **Reuse before adding.** Use an existing placement or slot when the control belongs to one; create a new slot only for a genuinely new container. Every new optional scope starts hidden and follows progressive disclosure — enabling it is a separate reviewed decision, and upgrade must preserve existing choices.
4. **Core change control.** Editing `spec/ui-governance/` matches `guard spec/ui-governance` in [`core-paths.txt`](../../schema/core-paths.txt), so the PR carries the `core-change` label and a `## Why this must change the core` section answering the extension-first three questions; run `python3 scripts/hooks/core-change-check.py <PR_NUMBER>`.
5. **Verify.** From the repository root run `python3 scripts/ci/changed_ratchets.py --ui-only --base origin/main --head HEAD` plus the exemption/slot/agents tests, and `cd android && ./gradlew :spacepro:testDebugUnitTest :spacepro:lintDebug`; inspect changed screens in light and dark. The full contract is in [Core UI governance](../architecture/core-ui-governance.md).

## WebSpatial React 2.0 track (`web/`)

The web client in `web/` upgrades progressively when opened inside PICO OS 6's Chromium M138 spatial shell while keeping standard 2D browsers unaffected:

- **Dependencies**: `@webspatial/react-sdk@2.0.0` and `@webspatial/core-sdk@2.0.0` in `web/package.json`.
- **Zero-cost 2D loading**: `web/src/main.tsx` detects spatial runtimes inline and dynamically imports `web/src/views/SpatialBridge.tsx`, which mounts `<SpatialBoot>` and syncs `useSpatialReady()` to `document.documentElement.dataset.spatial` and `html.is-spatial`. Standard 2D browsers never download the WebSpatial SDK chunk.
- **Manifest**: `web/public/manifest.webmanifest` adds `xr_main_scene` (`type: "window"`, `1280 × 780`, `world_scaling: "dynamic"`, `world_alignment: "gravityAligned"`, `baseplate_visibility: "hidden"`).
- **Spatial materials & ergonomics**: `web/src/styles.css` scopes core `--xr-background-material: translucent|thin` and `--xr-back` rules strictly under `:is(html.is-spatial, html[data-spatial="true"])`, while `web/src/views/SpatialBridge.tsx` lazily loads `web/src/views/spatial.css` (`--sp-hit-min: 60px`, `--sp-gap-min: 16px`, `--sp-destructive-gap: 24px`, concentric radii, `rem`-based `>=17px` body scale) and defaults to the collapsed leading vertical rail without hover-peek spam or `autoFocus` keyboard traps.
- **Zero-backend Spatial Cockpit Demo**: Appending `?spatial=1&demo=1` (or selecting **Try Spatial Demo** when unpaired in spatial mode) lazily loads `web/src/views/SpatialCockpitDemo.tsx` showcasing the collapsed rail (`Inbox / Agents / Fleet / Approvals`), single bottom pill ornament, companion Agent subwindow, multi-window `initScene` triggers, and 1-tap approval chips with zero hub setup.
- **Multi-window launch**: `web/src/lib/spatial.ts` exposes `openSpatialScene()`, `openAgentSpatialWindow(machineId, sessionId)` (wired in `web/src/views/shell/chat/ChatView.tsx` and `web/src/views/AgentMenus.tsx` for Agent sessions only), and `openRemoteScreenSpatialWindow(machineId)` (wired in `web/src/views/machines/MachineDetail.tsx`).

## Localization (`en`, `zh-Hans`, `ja`)

All user-facing copy ships simultaneously in English, Simplified Chinese, and Japanese (`docs/protocol/i18n.md`):

- Native Android (`:spacepro`): `android/spacepro/src/main/res/values/strings.xml`, `android/spacepro/src/main/res/values-zh/strings.xml`, `android/spacepro/src/main/res/values-ja/strings.xml`, checked by `scripts/app/android_i18n_check.py`.
- WebSpatial (`web/`): `web/src/i18n/locales/en/agentmenus.json`, `web/src/i18n/locales/zh-Hans/agentmenus.json`, `web/src/i18n/locales/ja/agentmenus.json`, `machines-machinedetail.json`, and `spatial.json` in all three locales, checked by `web/src/i18n/catalog.test.ts`.

## Environment setup and local build

### Prerequisites

- **JDK 21** (required by Gradle 9.8.2 and `android/build-logic` `jvmToolchain(21)`).
- **Android SDK** with `platforms;android-35`, `build-tools;35.0.0`, `platform-tools`, and `platforms;android-37.0` (`:spacepro` compiles against it, as does the sibling `:app` module):

```bash
brew install --cask android-commandlinetools
export ANDROID_HOME="$HOME/Library/Android/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
mkdir -p "$ANDROID_HOME/cmdline-tools"
ln -sfn /opt/homebrew/share/android-commandlinetools/cmdline-tools/latest "$ANDROID_HOME/cmdline-tools/latest"
yes | sdkmanager --sdk_root="$ANDROID_HOME" --licenses
sdkmanager --sdk_root="$ANDROID_HOME" \
  "platform-tools" \
  "platforms;android-35" \
  "build-tools;35.0.0" \
  "platforms;android-37.0" \
  "build-tools;37.0.0"
```

- **PICO CLI** (optional): install it with `npm install -g @picoxr/pico-cli` and check the environment with `pico-cli doctor --format json` ([installation guide](https://developer.picoxr.com/document/pico-cli-installation-guide.md)). Those are the only PICO CLI commands this guide relies on; for anything else (device, app or project commands) use `pico-cli --help` and the [official PICO CLI documentation](https://developer.picoxr.com/document/pico-cli/), since command names change between CLI releases.

### Building and testing the native APK

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

cd android
./gradlew :spacepro:testDebugUnitTest :spacepro:lintDebug :spacepro:assembleDebug :spacepro:assembleRelease
```

Optional overrides for personal/store package IDs and version numbers:

```bash
./gradlew :spacepro:assembleRelease \
  -PpersonaSpaceProApplicationId=com.example.yourorg.persona.spacepro \
  -PpersonaSpaceProVersionCode=1 \
  -PpersonaSpaceProVersionName=V1.0.0
```

Generated APKs:
- Debug APK (signed with Android debug key, ready for sideloading): `android/spacepro/build/outputs/apk/debug/spacepro-debug.apk`
- Release APK (R8 shrunk, unsigned until signed with your release keystore): `android/spacepro/build/outputs/apk/release/spacepro-release-unsigned.apk`

### Verifying 16 KB alignment (`0x4000`) and APK metadata

```bash
APK=android/spacepro/build/outputs/apk/debug/spacepro-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c -P 16 4 "$APK"
"$ANDROID_HOME/build-tools/35.0.0/aapt2" dump badging "$APK" | grep -E "package:|targetSdkVersion:|native-code:|launchable-activity:"
apkanalyzer apk summary "$APK"
```

Verify every packaged `.so` has uncompressed storage (`compress_type == 0`), a 16 KB ZIP offset, and `PT_LOAD p_align >= 0x4000`.

### Building and testing WebSpatial (`web/`)

```bash
cd web
npm run check:deps
npm run lint
npm run typecheck
npx vitest run src/lib/spatial.test.ts src/i18n/catalog.test.ts src/lib/manifest.test.ts
npm run build
npm run build:core-only
```

## Phase 1 hardening (#21529)

Use an HTTPS hub URL when pairing over a LAN or VPN. A QR code containing an HTTP address, certificate fingerprint and TLS port can still select its HTTPS endpoint. For local debugging, the headset accepts HTTP at `localhost`, `127.0.0.1` and IPv6 loopback over an ADB reverse tunnel.

- **Detached Agent windows stay bound**: `android/spacepro/src/main/kotlin/persona/spacepro/state/DetachedWindowBinding.kt` resolves a pop-out window's Agent from its own bundle once. A window restored without one adopts the pop-out that existed when it first appeared and never follows later pop-outs, the selected Agent or the first session; with nothing to adopt it asks to be opened again.
- **Remote Screen survives cold starts and reconnects**: `android/spacepro/src/main/kotlin/persona/spacepro/state/RemoteScreenTargets.kt` derives a window's target from the machine list and the connection recorded when the workspace connects. A `persona.spacepro.ACTION_OPEN_REMOTE_SCREEN` deep link for a machine the hub has not listed yet opens its window, which shows "waiting for this computer" until the machine appears; it never switches to another machine. Once the hub has listed its computers and the requested one is not among them, the window says so. A hydrated window uses the hub address the client was paired with; one opened from the computer list uses the route the connection is currently on.
- **Live screens follow the hub's `screen-share` module**: `android/spacepro/src/main/kotlin/persona/spacepro/state/HubModuleFlags.kt` holds the one rule, and every entry reads it through `SpatialUiState.screenShareAllowed`. A hub that publishes `modules` without `module.screen-share` hides its computers' live screens; an older hub that publishes no module flags keeps them. The flags come from the hello and from the managers roster, whichever is newer: the module is switched when the default assistant restarts, and that brings no new hello. They are kept per hub, so the last answer stands until the first hello. A window already open drops its page, which ends the stream, and says that screen sharing is turned off on the Persona server, with no Reconnect button; it resumes when the module is on again, as it does for a computer that comes back online. A saved desk layout keeps its screen meanwhile.
- **Terminal fits its window and takes a keyboard**: `android/spacepro/src/main/kotlin/persona/spacepro/state/TerminalGeometry.kt` fits columns and rows to the measured panel (replacing the fixed 88 × 26) and reports them to the hub as `terminal_input` `control`; `android/spacepro/src/main/kotlin/persona/spacepro/state/TerminalKeyMapper.kt` turns hardware keyboard keys into the key names `POST …/keys` takes (`enter`, `ctrl+c`, `shift+tab`, `f5`), the same names as the phone app and the web, queued so they reach the hub in the order typed. Tap the terminal output to type into it; Ctrl+Shift+letter (the usual copy / paste chord) is left to the system rather than sent as Ctrl+letter. Resizes are debounced while a window is dragged, and a reconnect resubscribes at the fitted size. When a session shows in both the inspector and its pop-out window, only the pop-out sets the size (`android/spacepro/src/main/kotlin/persona/spacepro/state/TerminalViewportArbiter.kt`) and the inspector follows; closing the pop-out hands the size back. In Demo Mode, typed text stays on the current `$ ` prompt line until Enter.
- **Voice orb records**: `android/spacepro/src/main/kotlin/persona/spacepro/voice/SpaceProVoiceEngine.kt` captures the microphone and runs the headset's speech recognizer, and `android/spacepro/src/main/kotlin/persona/spacepro/voice/VoiceOrb.kt` names the states the orb shows; `Listen` starts listening (asking for the microphone once), shows partial results and offers a separate review step. Stop ends recording. Send becomes available only for the final text and its original writable Assistant conversation. A headset without a speech service (or a model for the language), a refused microphone, no hub connection or a recognizer error each shows its own message.
- **Deferred to a later phase**: what Phase 1 left open is covered in "Phase 2 (#21529)" below. The unused `com.pico.spatial.sense` and `com.pico.spatial.tracking` dependencies were removed; add them back with the feature that uses them.

## Phase 2 (#21529)

What ships, what needs a headset to confirm, and what is still deferred. Nothing here has been checked on a PICO Space Pro or the PICO Emulator yet; every item below that depends on the device says so.

- **3D voice orb**: `android/spacepro/src/main/kotlin/persona/spacepro/voice/VoiceOrbVisuals.kt` describes the orb for each `VoiceOrbState` as plain data (sizes, colours from `SpatialAccents`, breathing while idle and listening, a glow when speech is heard, a spin while sending, a dimmed unavailable state and a short shake on error), pinned by JVM tests. `android/spacepro/src/main/kotlin/persona/spacepro/ui/VoiceOrbScene.kt` turns it into PICO ECS entities (an unlit core sphere, a translucent shell and a point light placed outside the shell, so its highlight shows the spin) inside a `SpatialView` on the main thread, plays each entity's tracks as one grouped animation (a second play would replace the first), restyles only when the state changes and releases every resource when the window closes. When the engine refuses a resource, or off a PICO device, the window draws the flat gradient orb instead. The 3D stage is 160 dp wide, high and deep (`SpatialTokens.OrbStage`, the same size as the flat orb) inside the orb's 180 dp slot (`SpatialTokens.OrbSlot`) of the 620 × 560 × 380 dp orb window, and the live microphone level scales it. Device-gated: the sizes are in metres the SDK does not document, so the look is tuned on a headset.
- **Remote Screen input**: the window registers `personaScreenAndroid` on the hub `/screen` page (see "Page: `/screen/<machine id>`" in `docs/extensions/computer-use.md`), follows the page's phase in plain words in the title bar, and focuses the page when you take control, so a hardware keyboard types into it directly; focus goes back to the page after Reconnect and when the Type bar closes. A Type bar sends text plus Return and has Cmd+C, Cmd+V, Esc and Tab buttons (Ctrl+C and Ctrl+V on a computer that reports Linux or Windows); a hub whose page lacks `sendKeys` gets "update the hub" instead of silently dropped keys. Each computer in the sidebar has its own Remote Screen button. Reconnect loads the page again with a `?reload=<n>` query, since a URL that differed only by its fragment would not reload it. The native RFB codec, which could not connect to anything, was removed. Device-gated: how gaze and pinch map to clicks is noVNC's behaviour and is confirmed on a headset before it is documented.
- **App Functions**: `BasePersonaAppFunctionService` declares its entry functions with `androidx.appfunctions` 1.0.0; its compiler generates `PersonaAppFunctionService` and the function XML, and the manifest registers the service with `BIND_APP_FUNCTION_SERVICE`. Each function only starts `LaunchActivity` with the same intent action and extras as the `am start` examples (`android/spacepro/src/main/kotlin/persona/spacepro/hooks/AppFunctionDispatcher.kt`). The one difference is `enterDemo`: it replaces the workspace (it disconnects the hub and drops an unsent draft and photos), so while Persona is connected to a hub the App Function returns `accepted=false` with a "connected to a hub" detail and leaves that switch to the person. The `ACTION_ENTER_DEMO` intent has no such check and still switches, as it did before App Functions. `openAgentWindow`'s ids and `openRemoteScreen`'s `machineId` default to null, so the function XML publishes them as optional and a caller can leave them out. Without a `machineId`, `openRemoteScreen` shows the computer already chosen, else an online computer with Screen Sharing on, then any online computer. Identifiers are `persona.spacepro.hooks.BasePersonaAppFunctionService#<method>`, so renaming a method is a public change. Callers today are `adb` only (the platform also lets Persona's own package call them); a system assistant needs `EXECUTE_APP_FUNCTIONS`, and PICO does not document one that calls App Functions, so the functions are ready for system assistants and testable with adb. Settings and the Agents hooks panel show whether App Functions are available on the system; that check reads the API level and the App Functions manager, not whether the system has indexed Persona's functions. A function returns `accepted=true` / "requested" once Android has the start request, which a background-start block can still stop without telling the caller. Device-gated and unverified on a device: PICO OS 6 must report API 36 or later, and indexing on API 36 (as opposed to 37) has not been checked.
- **Photo attachments**: the composer's Take photo button asks the system camera app (`ACTION_IMAGE_CAPTURE`) for a picture through `android/spacepro/src/main/kotlin/persona/spacepro/photo/PhotoCaptureActivity.kt`, scales it on the phone composer's size ladder (`android/spacepro/src/main/kotlin/persona/spacepro/photo/PhotoSizingPolicy.kt`) within the hub's image limits for the session's agent, uploads it to the computer's attachments and sends it in an `<attached_images>` block as the phone does. Each missing piece degrades to a plain message: no camera, no camera app, refused access, cancelled (silent), offline, too large, an older hub. A message that fails keeps its words and the uploaded photo, so retrying does not upload again. The camera button sits next to the text field in the Assistant and session composers; Demo Mode hides it. The manifest declares `android.hardware.camera.any` as not required, so a headset without a camera can still install the app. Device-gated: whether PICO OS ships a camera app that answers the intent.
- **Deferred**: a native RFB client in place of the hub `/screen` page, in-app camera capture (waits for device evidence that `CameraManager.getCameraIdList()` is non-empty on a Space Pro), and CameraX scanning.

## Overview in the main window (#44151)

For people checking the day and following several conversations, select **Overview** just below Persona in the
sidebar, from either Assistant or Agents. In focus mode, use the title bar on the Assistant or Agents list.
The regular start page and the two primary destinations stay unchanged. **Float overview** on the page opens the
compact companion. **Bring overview here** recalls it. Opening a desk preset still controls the floating window
independently.

- The tiles open Computers, Usage, Knowledge and To-dos. The ring shows the online fraction. Each bar in Usage
  corresponds to a calendar day, ending today. A missing day never inherits the previous day's total. Knowledge
  reports only the displayed category or filter. Today's tasks are open to-dos due on the headset's local day.
  The tile opens that same set. **All tasks** returns to the regular filters. A new quick task has no due date,
  so adding one also reveals the open list.
- **Needs you** uses the same actionable requests as the floating toolbar. Select a specific row to review that
  occurrence in the right window. No choice is submitted by opening it. Sensitive requests omit their source
  titles. To-do decisions and sessions awaiting attention without a card appear separately.
- **In progress** and **Unread** use the shared Android Overview projections with the current mute preferences.
  The headset lists unread Inbox summaries separately because these compact records do not carry all of the
  phone's triage fields. Upcoming and completed work use the same local-day rules as the companion.
- Select a pending or completed to-do, Inbox entry or Agent to open its existing view. Back returns to the
  overview and restores the scroll position. Back again restores the original home, even after opening an
  Agent or switching a workbench between native and web. A new server generation starts a separate visit.
- The page reuses live session updates and the workbench refresh. If a companion is already refreshing the same
  data it remains the single periodic reader. Explicit refresh also retries the live computer, session and
  request snapshot. Offline and incomplete snapshots are identified. The page never
  expands work, writes a decision or changes a connection on its own.

## Overview glance window (#21529)

A small window (`persona_overview_window`, 440 × 640 dp) with the web Overview's morning glance, to read with a head turn while working in other windows: what needs you (with Review, which opens the cockpit's reviewer), what to follow up (overdue marked, at most three of the last week, then due today and in the next three days, then those waiting on someone; older or extra overdue ones are counted in one line), what was done yesterday, the computers online with their CPU and memory (75 % and 90 % raise the colour, as on the web), and today's and yesterday's tokens. `android/spacepro/src/main/kotlin/persona/spacepro/state/OverviewGlance.kt` builds it from what the cockpit already reads (to-dos, machines, pending interactions, `/usage/days`) plus each computer's latest `/metrics` sample, following `web/src/lib/morning.ts`; it is pinned by JVM tests. The window reads the hub again every minute while it is open. "Done yesterday" counts to-dos closed yesterday in the headset's time zone, not the briefing routine's `brief`, which this client does not read.

**No head-locked or follow window on PICO OS 6.** PICO Spatial SDK 6.3.4 (checked with `javap` on the BOM's `ui-foundation`, `ui-platform` and `core` artifacts) gives a `WindowContainer` only a default size, form, world scale and a `Placement` beside another container (top, bottom, left or right); `SpatialNavigator` can open, close, minimize and restore one, and `SpatialContainerRecenterManager` only reports the system Recenter. Nothing moves an open window or keeps it in front of the head. Head anchoring exists only for ECS entities (`AnchorEntity` / `AnchorComponent` with `AnchorTarget.createCameraTarget()`), and PICO documents `AnchorEntity` as effective only in Full Space, which would hide every other window. So the Overview is an ordinary world-fixed window the user can drag anywhere, and the **Float overview** button on the main Overview page opens it; while it is open the same button reads **Bring overview here** and closes and reopens it, so the system places it again where the user looks. The system Recenter (hold the Home button) also brings every window back. Device-gated: where PICO OS 6 places a reopened window has not been checked on a headset.

## Installing and launching on PICO Space Pro

### Option A: Native APK via ADB

Enable Developer Mode and USB Debugging on the headset, verify `adb devices`, then install:

```bash
# Direct ADB install (debug APK)
adb install -r android/spacepro/build/outputs/apk/debug/spacepro-debug.apk

# Launch the main cockpit
adb shell am start -n com.example.persona.spacepro/persona.spacepro.platform.LaunchActivity

# Optional: trigger PICO OS 6 hook intents directly
adb shell am start -a persona.spacepro.ACTION_ENTER_DEMO -n com.example.persona.spacepro/persona.spacepro.platform.LaunchActivity
adb shell am start -a persona.spacepro.ACTION_START_QR_PAIRING -n com.example.persona.spacepro/persona.spacepro.platform.LaunchActivity

# Optional: the same entry functions as App Functions (the system must report API 36 or later)
adb shell getprop ro.build.version.sdk
adb shell cmd app_function list-app-functions --package com.example.persona.spacepro
adb shell "cmd app_function execute-app-function --package com.example.persona.spacepro --function 'persona.spacepro.hooks.BasePersonaAppFunctionService#enterDemo' --parameters '{}'"

# Optional: check what the photo button can use
adb shell pm list features | grep camera
adb shell cmd package resolve-activity -a android.media.action.IMAGE_CAPTURE
```

On first launch, **Scan or sign in** opens Connection, where you can scan the pairing code or enter an address.
To try the client without a server on an isolated test installation, use the demo intent above. Check the title bar
for **Exit demo**. The demo uses local data and cannot establish real microphone, remote control or pairing behavior.

### Option B: WebSpatial instant launch (no APK install)

Serve the built Persona hub UI over HTTPS (`https://<hub address>`), then open `https://<hub address>/?spatial=1` in the headset's browser. To start it from a computer instead, use the URL-launch command your PICO CLI version lists in `pico-cli --help`.

You can also preview spatial CSS and multi-window affordances in a desktop browser by appending `?spatial=1` to any Persona web URL.

## Packaging and publishing to PICO Vibe Lab and PICO Store

### 1. Regenerate layered 3D launcher icons (`PXRC-Package-R1001`)

When updating the three 1024 × 1024 icon layers, regenerate the layer PNGs, their SDF maps and the `icon_3d_list` / `icon_sdf_list` arrays with PICO's official spatial icon tooling (see the PICO developer documentation for the current tool and its options), and replace the files under `android/spacepro/src/main/res/` in place.

Confirm `array/icon_3d_list`, `array/icon_sdf_list`, `icon_3d_layer_{0,1,2}.png`, `icon_3d_sdf_{0,1,2}.png`, and `mipmap-xxxhdpi/ic_spatial_launcher.png` are present in the release APK via `aapt2 dump resources`.

### 2. Sign the release APK

Never commit keystores or signing passwords to git. Sign `android/spacepro/build/outputs/apk/release/spacepro-release-unsigned.apk` locally after aligning to 16 KB boundaries:

```bash
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -f -P 16 4 \
  android/spacepro/build/outputs/apk/release/spacepro-release-unsigned.apk \
  spacepro-release-aligned.apk

"$ANDROID_HOME/build-tools/35.0.0/apksigner" sign \
  --ks /path/to/your-release.keystore \
  --ks-key-alias <key-alias> \
  --out spacepro-release-signed.apk \
  spacepro-release-aligned.apk

"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose spacepro-release-signed.apk
```

### 3. Publish via PICO Vibe Lab

`android/spacepro/vibelab.yaml` follows the PICO Vibe Lab publishing schema (`category: application`, `tech_stack: android_spatial`, `version.name: V1.0.0`). Store-review captures belong in a local `assets/` directory inside `android/spacepro` (ignored by `android/spacepro/.gitignore`):

- `assets/icon-1024.jpg` (1024 × 1024 JPEG review icon)
- `assets/landscape-2560x1440.png` (2560 × 1440 hero screenshot from headset)
- `assets/detail-1-cockpit.png` through `assets/detail-4-remote-screen.png` (2560 × 1440 runtime screenshots)

Then publish from `android/spacepro/` with the Vibe Lab release client for your region. It is published on npm with a region suffix (`@picoxr/pico-release-cli-us` or `@picoxr/pico-release-cli-row`); its sign-in, upload and status commands are listed by its own help, so check them before scripting anything:

```bash
cd android/spacepro
npx @picoxr/pico-release-cli-<us|row> --help
```

### 4. PICO Store submission checklist

- Unique production `applicationId` passed via `-PpersonaSpaceProApplicationId` (replace `com.example.persona.spacepro`).
- Release APK signed with a release keystore (`v2`/`v3` scheme) and verified with `zipalign -c -P 16 4` and 16 KB ELF `p_align == 0x4000`.
- `PXRC-Package-R1001` 2–3 layer 1024 × 1024 spatial icon + SDF maps verified inside the signed release APK.
- Camera (`CAMERA`) and microphone (`RECORD_AUDIO`) permission rationales declared in the store privacy listing (used solely for hub QR pairing, photos you attach to a message and voice prompts; all are optional when using manual pairing or Demo Mode).
- Runtime captures verified on physical PICO Space Pro hardware in both light/dark environments and passthrough mixed reality.
