# Bellatrix

[![Build Release APK](https://github.com/Zaineedyou/Bellatrix/actions/workflows/build-release.yml/badge.svg)](https://github.com/Zaineedyou/Bellatrix/actions/workflows/build-release.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/Zaineedyou/Bellatrix)](https://github.com/Zaineedyou/Bellatrix/releases/latest)

Bellatrix turns an Android device into a coherent desktop workspace: floating windows, a real
taskbar, a start menu, an action center, and a full suite of built-in utilities. One runtime drives
the whole shell. Guest apps, terminals, files, and coding agents all open inside Bellatrix windows
using Bellatrix UI — there is no second home screen or parallel desktop to switch to.

---

## Status

| Area | State |
|---|---|
| Shell | Production — desktop, taskbar, start menu, action center |
| Runtime | Single `App.runtime` for all guest apps and agents |
| UI | Native Bellatrix only |
| Release channel | GitHub Releases only |
| Signing | CI-held keystore via repository secrets |
| License | GPL-3.0 — see [`LICENSE`](LICENSE) |

## Features

### Desktop experience

- Movable and resizable floating windows with title bars, minimize, maximize, and true close
- Taskbar with pinned apps, running-window toggles, and per-window focus state
- Start menu with search, folders, and sortable app list
- Action center with Wi‑Fi, mobile data, volume, brightness, and battery controls
- Gesture-configurable swipe panels and terminal keybar

### Workspace apps

- **File Explorer** — browse, edit, share, and open files in guest apps
- **Browser** — GeckoView with Firefox's new-tab home and tab tray, Chrome-style download card and press-and-hold menu, finder, address-bar search, and Firefox add-ons from addons.mozilla.org
- **Notepad**, **music**, **video**, and **image viewer**
- **Installer** for Android packages
- **Terminal** with one taskbar window and reuse-on-tap behavior

### Settings and customization

- Native Bellatrix Settings with System, Linux, Coding Agents, and PC Update pages
- Coding Agents as a standalone top-level page with one card per agent and per-agent dropdowns
- Coding Agents picker in the taskbar's Widget Zone; agents are not duplicated in the app drawer
- Themes, wallpapers, colors, icon packs, fonts, taskbar, and home gestures
- Guest-editable native UI scripting (look.toml + embedded ui.lua) for the taskbar, start menu, action center, Settings cards, windows and home tiles
- OWL widget engine with native schemas and live-data previews
- PC Update with GitHub Release changelog, an in-launcher **Download & Install** button, and — depending on state — a Chrome/open-release button or a shell install through Shizuku/Sui

### Reliability

- Crash diagnostics copy a full report to the clipboard and save a backup locally
- Release builds are signed, checksummed, and published only from CI
- A `v*` tag without a matching changelog entry fails the release job

### OWL ricing

Bellatrix home is hard-coded to one page. Widgets and faces are ordinary tiles on that native home;
an owl file's `page:` is ignored, and tiles may overlap. Long-press empty home to create a widget file
or to edit the two declarative surface files: `~/.config/bellatrix/widgets/home.owl` and
`~/.config/bellatrix/widgets/taskbar.owl`. `home.owl` draws over the real desktop area; `taskbar.owl`
restyles the real native taskbar views themselves — there is no second taskbar. They start transparent,
so the shipped Bellatrix look stays; set an opaque `background`, `radius`, `border`/`borderColor`,
`padding`, a visible `Flex`/`Row`/`Column` `gap`, or a visible `Text` color in `taskbar.owl` to change
the native bar. Lay modules out with `Flex`, `Box`, `Anchor` and the `anchor` property (owl 24),
Waybar-style. A new `widget-*.owl` or `face-*.owl` uses its root Box/Flex/Anchor `width`, `height`,
`size`, `fill`, `offset` and `anchor` for its starting rectangle. Hold a tile, then drag its body to
move or drag only the one bottom-right grip to resize freely in pixels — a quick swipe never moves a
tile, so taps keep working. There is no grid snapping, no visible home border and no ring of edge dots.
Holding a tile and releasing opens Bellatrix's own native context-menu popup with remove, edit and
lock/unlock; a locked tile keeps its exact pixels and cannot be moved or resized. There is no
always-visible dropdown button. Edit starts a Coding Agent session, or opens the standalone Coding
Agents settings page when no agent is installed.
The empty home invite opens Bellatrix's native editor, so creating files never requires Linux or a
coding agent.

This is the Linux-style ricing path: every widget is one ordinary `.owl` text file. Edit it, save it,
and the native home redraws within a second; run `owl-check <file>` for an error report and a PNG
preview before saving if you want the same feedback loop as a Linux status bar config. `home.owl` and
`taskbar.owl` are the two declarative surface files; `taskbar.owl` restyles the real native taskbar
views, while the rest of Bellatrix — windows, start menu, settings and themes — stays native.

### Native UI scripting

Coding agents can also edit two files in `~/.config/bellatrix/native-ui/` to change Bellatrix's native
views themselves. `look.toml` uses `[[rule]]` blocks that match a real view by resource id or class in
one of the native surfaces — home, taskbar, start menu, action center, settings, window, drawer or
dialog — and change its size, padding, background, border, text, icon or visibility in place. `ui.lua`
runs inside Bellatrix's one `App.runtime` and hooks clicks, long-presses and gestures, edits native
adapter data, pins taskbar apps, opens the existing Settings page and changes window decorations.
Both files are watched while the launcher runs, so a save reaches the views already on screen within a
second; `errors.txt` beside them reports anything ignored. In this MiDesk fork the shipped files hold
the MiDesk preset instead of neutral templates; `examples/` still holds active taskbar and Settings
scripts. `README.md` in that directory is the selector,
property and API reference. This is not a theme picker, a second home, a second Activity or a
replacement renderer: the views being changed are Bellatrix's own.

## Privacy

The full policy lives in [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) in this
repository (Settings → Privacy → Privacy Policy opens it).

Bellatrix is open source under GPL-3.0 ([`LICENSE`](LICENSE)); you do not
need an account, and there is no Bellatrix server or telemetry. The full
source is this repository, releases are signed and published only from
GitHub Actions with their SHA-256 in the release notes, and
[`THIRD_PARTY.md`](THIRD_PARTY.md) lists every bundled, downloaded and
proprietary component. Where the code enforces consent only loosely, this
section says so instead of promising more than the code does — read it as
the behaviour the current build actually has.

Linux guest apps get the phone's microphone and screen only through
Bellatrix, and only while a guest is actively using them. The guest this
is built for is **Altair** — **[Zaineedyou/RustCord-arm64](https://github.com/Zaineedyou/RustCord-arm64)**,
the Bellatrix (arm64/phone) edition of the Altair Discord client
(upstream: [VRonGitHub/RustCord](https://github.com/VRonGitHub/RustCord)):
its login, voice calls, Go Live screen sharing (own window or the full
phone screen, with system audio), voice changer and always‑online
presence all run through the paths below, which is why they exist. Altair
is a separate program you install inside Linux; it is not built into the
Bellatrix APK. Bellatrix cannot tell *which* guest app wrote a request —
any app running in Linux under your user can ask the same way — and the
capture FIFOs sit in the shared guest runtime directory, readable by any
Linux process. Treat guest apps as code you trust, exactly as on a desktop
Linux: whatever Altair (or any guest) does with samples it receives —
including sending them to Discord — is that app's behaviour, not
Bellatrix sending data anywhere itself. You can audit Altair's side in
its repository above.

- **Microphone.** AudioBridge opens the microphone only while something in
  Linux is recording (a voice call, a recorder); without the recording
  permission it feeds silence instead. Samples go to the guest through a
  local FIFO (`mic.fifo`) in Bellatrix's private runtime directory;
  Bellatrix stores no copy and has no network path for them. The Linux
  session service carries the microphone foreground-service *type* from
  session start whenever you have granted the recording permission, so
  Android keeps delivering audio while Bellatrix is in the background
  during a call. The type is not the microphone itself — the recorder
  opens only for an actual Linux recording.
- **Screen sharing (Android 9 / API 29 and newer).** A guest (Altair's Go
  Live full-screen source) asks by writing `screen-share.request` in the
  runtime dir. Bellatrix then shows Android's own recording prompt;
  nothing is captured unless you approve it, and a refusal is left in
  `screen-status.txt` for the guest to report. On approval,
  `ScreenShareService` mirrors the screen into a hardware H.264 encoder
  and writes the finished packets to a local FIFO (`screen.fifo`).
  Bellatrix keeps no copy and uploads nothing; its only writes are to
  that FIFO (if creating the FIFO itself fails, the writer falls back to
  a plain file at the same path in Bellatrix's private runtime dir — a
  known rough edge, logged under `screen-share`) and small text status
  files. Capture stops when the guest removes its request (the bridge
  polls every 500 ms and stops the service), when you stop the projection
  (system UI or the service notification's Stop action), or when the
  guest closes the share. The ongoing notification is there whenever
  this runs. Two honest limits: while the request file exists, the
  bridge may show the prompt again — at most once a minute, and a failed
  start suppresses it for a minute — because it cannot tell a refusal
  from a guest that still wants to share; and on Android 8 (API 26–28,
  which Bellatrix otherwise supports) the prompt appears but the capture
  service stops itself, so full-screen sharing needs Android 9+.
- **System audio with a share.** Only with the microphone permission
  granted, and on the same Android 9+ approved projection, Bellatrix also
  captures what the phone plays (games, video players) into
  `screen-audio.fifo` for the guest's share audio track, with the same
  local-only, stoppable behaviour. Apps that forbid capture still read as
  silence.
- **Widget audio and dictation.** Widgets can ask for the audio other apps
  play (`android.audio`) to draw level meters: Bellatrix reads it through
  the same kind of approved projection, keeps only the computed levels in
  memory, and stops reading when no widget is listening — nothing is
  recorded or saved. Dictation prefers Android's on-device speech
  recognizer but falls back to the system's regular recognizer (which may
  use a network service) when no on-device model is available; only the
  recognized text reaches the widget.
- **No advertising or analytics.** Bellatrix contains no ad SDK and no
  analytics/telemetry SDK: the Start Menu's former native-ad slot and the
  Google Mobile Ads / User Messaging Platform libraries were removed, along
  with the advertising-ID permissions. (Google's Play In-App Updates
  library remains linked for the update check; PC Update itself reads this
  repository's GitHub releases.) The Browser, Linux guest apps and widgets
  have their own network traffic (sites you visit, `addons.mozilla.org`,
  Void package repos, widget URLs). Crash reports are local only: on an
  uncaught exception the report goes to your clipboard and to
  `Download/Bellatrix-crash.txt` (plus a timestamped copy under
  `Download/Bellatrix/`); it is never sent anywhere unless you share it
  yourself.

### Permissions, and why each is there

Android shows Bellatrix's permission switches under Settings →
Permissions, and Android keeps the final say on each one. In the manifest:

| Permission | Why |
|---|---|
| `RECORD_AUDIO` | Guest voice/recording (above), widget speech and audio-level capture, share audio. Asked at runtime. |
| `CAMERA` | The torch widget (camera flashlight, no pictures) and websites in the Browser that ask for camera — per-site prompt, like Firefox. |
| `ACCESS_COARSE_LOCATION` | Approximate location for widgets (weather) and `bellatrix location`, only after a tap/widget asks; coarse only, never fine/GPS. |
| `READ_CALENDAR` | Calendar widgets and `bellatrix calendar`, only after a tap asks; read-only. |
| `READ_MEDIA_IMAGES` / `AUDIO` | MediaStore libraries the photo picker, music player and media widgets browse. `READ_MEDIA_VIDEO` and `ACCESS_MEDIA_LOCATION` are also declared for the same media surface (video library / photo location metadata that MediaStore only reveals with them); revoking any of them only narrows what those pickers can list. |
| `READ/WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE` | Shared storage for files and for binding the phone's storage into Linux. "All files access" is a separate Android setting you grant yourself; without it Linux only sees the folders you pick and what it created. `requestLegacyExternalStorage` is set for older Android versions. |
| `QUERY_ALL_PACKAGES` | The drawer, Start Menu and app lists must enumerate installed apps (and detect Shizuku/Sui). A launcher cannot work without this. |
| `READ_BASIC_PHONE_STATE` | Basic telephony state for the `android.sim` widget (SIM present, carrier, signal, roaming). Normal-level, no prompt; the stronger phone permission (network type, which SIM calls use, device IDs) is **not** requested. |
| `BLUETOOTH_CONNECT` / `BLUETOOTH` | AirPods battery/status for widgets and `bellatrix airpods`, only when you connect them. |
| `POST_NOTIFICATIONS`, `VIBRATE`, `MODIFY_AUDIO_SETTINGS`, `WAKE_LOCK` | Service and download notifications, haptics, volume/brightness controls, keeping the Linux session's work running. |
| `ACCESS_LOCAL_NETWORK` | On Android versions that gate it, reaching LAN devices from Linux guest apps and widget `http`/`ws` calls. |
| `REQUEST_INSTALL_PACKAGES` / `REQUEST_DELETE_PACKAGES` | The built-in Installer and uninstall flows you start yourself. |
| `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Browser, updates, widgets, ads and Linux networking, plus the Wi‑Fi controls in the action center. |
| `SET_WALLPAPER` | Settings → Personalize → Background. |
| `WRITE_SETTINGS` | The Mouse settings pointer-speed slider writes Android's `pointer_speed` system setting; requested through Android's "Modify system settings" screen only when you move the slider. |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | Guest `screen-share.request` full-screen sharing and widget audio levels — only after Android's own recording prompt, with its ongoing notification while running. |
| `FOREGROUND_SERVICE*` (`SPECIAL_USE`, `MICROPHONE`) | The Linux session service and microphone delivery during calls — the microphone foreground-service *type* is present while the session runs if you granted recording; the recorder itself opens only while a guest records. |
| Notification-listener access (special access, not a permission) | Only if you grant it in Android Settings: widgets read notification dots, what's playing and Do Not Disturb state. Nothing is read before you grant it; revoke it there any time. |
| Shizuku/Sui (not a permission) | Only if you set one up: a shell for "Install with shell" in PC Update. Root is recognised as UID 0 *through* the Shizuku/Sui binder — there is no direct `su` path. |

Two manifest facts worth knowing: `allowBackup` is on but the backup
rules declare no includes (`res/xml/data_extraction_rules.xml` has an
empty cloud-backup block), so app data is not configured for cloud
backup; and `usesCleartextTraffic` is allowed app-wide because the
Browser, widgets and local services use plain `http` — don't enter
secrets into cleartext pages.

In short: Bellatrix is a launcher you can read end to end. Capture needs
your tap on Android's own prompts, the captured media stays on the phone
in local FIFOs for the guest app you chose to run, there are no ads and
no analytics anywhere in the app, and everything else network-shaped is a
website, package repo or update check you can watch in the app that makes
it.

## Requirements

| Component | Version |
|---|---|
| JDK | 17 or newer |
| Android SDK Platform | 36 |
| Android Build Tools | 36.0.0 |
| NDK | 30.0.16248370 |
| CMake | 3.31.1 |
| Gradle wrapper | 8.11.1 |
| Kotlin | 2.4.21 |
| Android Gradle Plugin | 8.9.2 |

- Minimum SDK: **26** (Android 8.0)
- Target SDK: **36**
- Primary ABI: **arm64-v8a** — bundled guest binaries are arm64 only
- Application ID: `com.bellatrixos`

Third-party libraries (GeckoView, AndroidX, Media3, Glide, Gson, and others) are consumed as
Gradle dependencies. Third-party components keep their own license terms; see
[`THIRD_PARTY.md`](THIRD_PARTY.md).

## Install a release

1. Open the [latest GitHub Release](https://github.com/Zaineedyou/Bellatrix/releases/latest).
2. Download the signed `Bellatrix-<version>-<sha>.apk` asset.
3. Open the APK and accept Android's install prompt. If asked, allow Bellatrix to install unknown apps.
4. You can also open the release page in Chrome and tap the APK directly.

Inside Bellatrix, use **Settings → PC Update → Check for updates** to see the newest release version
and its changelog. The dialog's buttons depend on state: with the release APK attached,
**Download & Install** downloads it inside the launcher and hands it to Android's installer;
without an APK asset, **Download From Github** opens the release page instead. The second button
is **Install with shell** when shell access is ready (it downloads and installs without leaving
the launcher), otherwise an **Open in Chrome** button to the same release page. Shell access
comes from Shizuku or Sui — root is recognised as UID 0 through that binder, and there is no
direct `su` path; without root, start Shizuku via USB debugging or Android 11+ wireless
debugging, then grant Bellatrix the shell permission from the update dialog. The same settings
page shows the current shell state.

For a still or moving wallpaper, use **Settings → Personalize → Background**. The picker accepts
any file; Bellatrix detects whether it is an image, an animated image or a video from the file
itself. A still picture becomes the phone's wallpaper, and Bellatrix's home draws that same wallpaper,
so changing it in Android Settings shows there too. On Android 9+ animated images Android can decode
animate as the live wallpaper; video formats play through the system media player when the device can
decode them, with their own volume slider and the Video type staying selected once set.

UiPhotos lists pictures already on the device from Android's media library once photo access is
allowed; Browse opens the system photo picker for anything not indexed yet. Setting the taskbar
alignment to Left also moves the app drawer to the bottom-left corner. Home's icon grid is a fixed
desktop: it does not scroll up or down.

If replacing a build signed with a different certificate, uninstall the old version first:

```bash
adb uninstall com.bellatrixos
```

## Build from source

Local builds are for development and debugging on your own machine. **Published releases must come from GitHub Actions.** (Coding agents working in a Bellatrix checkout on the phone-class device must not run Gradle there at all — see [`AGENTS.md`](AGENTS.md); CI verifies their changes.)

1. Create `local.properties` in the project root:

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

2. Run the checks and a debug build:

   ```bash
   ./gradlew :owl:test :owl:owlJar --no-daemon --stacktrace
   ./gradlew :app:assembleDebug --no-daemon --stacktrace
   ```

3. CI also compiles `patches/proot/fastpath/fastpath.c` into
   `app/src/main/jniLibs/arm64-v8a/libfastpath.so` with the NDK before the APK build.

### Release signing secrets

The release workflow requires all four repository secrets: on every run that can publish (branch
pushes, tags, same-repo PRs) the "Prepare signing" step **fails the build** when any secret is
missing, instead of producing an unsigned or differently signed APK. The one exception is a
*pull request from a fork*, which cannot read repository secrets at all: that step is skipped
and Gradle falls back to the standard debug keystore so the PR build still compiles — an
artifact only, never a GitHub Release. The same debug-keystore fallback applies to a purely
local build with no keystore configured (which is also why a locally built APK may need the old
build uninstalled first, per "Install a release" above).

| Secret | Description |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded JKS keystore (`base64 -w0 keystore.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias |
| `ANDROID_KEY_PASSWORD` | Key password |

The keystore is never committed to this repository.

## Release process

Signed release APKs are published only by GitHub Actions from `v*` tags; do not distribute locally
assembled builds.

1. Add the version section to [`CHANGELOG.md`](CHANGELOG.md).
2. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Push `master` and wait for **Build Release APK** to succeed.
4. Push the `v<version>` tag. GitHub Actions then:
   - builds and signs the APK from CI,
   - generates the release body from the changelog section,
   - records SHA-256, version code, commit list, and full changelog link,
   - uploads the APK to the GitHub Release.

A tag without a matching changelog section is rejected. This keeps every release documented.

## Project layout

```text
app/src/main/kotlin/com/bellatrixos/   Application sources (Kotlin)
app/src/main/res/                      Resources
app/src/main/assets/                   Shaders and bundled assets
app/src/main/AndroidManifest.xml       Manifest
app/build.gradle.kts                   Build configuration and dependencies
patches/proot/fastpath/                CI-built fast-path native source
tools/                                 Legacy APK signing utility (no keys stored here)
.github/workflows/                     GitHub Actions build and release workflow
CHANGELOG.md                           Source of truth for release notes
LICENSE                                GNU GPL v3
NOTICE                                 Attributions for bundled and linked third-party software
THIRD_PARTY.md                         Third-party components, versions and licenses
```

## Troubleshooting

- **`SDK location not found`** — create `local.properties` as shown above.
- **`aapt2` fails on ARM hosts** — build on x86_64 with a full Android SDK, or use GitHub Actions.
- **Install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`** — uninstall the previous build first.
- **Release has empty notes** — add a `## [<version>]` section to `CHANGELOG.md` before tagging.

## Crash reports

On an uncaught exception, Bellatrix builds a report with device details, the full stack trace, and
recent logcat output. It copies the report to the clipboard and saves a backup to
`Download/Bellatrix-crash.txt`, falling back to private app storage when external storage is
unavailable; a second handler also writes a timestamped copy under `Download/Bellatrix/`. The
report is never sent anywhere on its own — sharing it is yours to do.

## UI consistency

All Bellatrix features, including OWL widgets, the taskbar, themes, and Coding Agents, use the native Bellatrix UI only.

## License

Bellatrix is free software licensed under the **GNU General Public License, version 3**.
See [`LICENSE`](LICENSE) for the full text. Third-party components are under their own licenses:
see [`THIRD_PARTY.md`](THIRD_PARTY.md) and [`NOTICE`](NOTICE). GeckoView is under the Mozilla Public
License 2.0.

This project is not affiliated with Microsoft and is not Microsoft Windows or Windows 365. It is not
affiliated with Mozilla, and its Browser is not Mozilla Firefox.
