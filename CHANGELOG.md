# Changelog

All notable changes to Bellatrix are documented here. Every GitHub Release body is generated
from the matching section of this file by GitHub Actions, so a `v*` tag without a section fails
the release build instead of shipping notes-free update.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Bellatrix uses
`MAJOR.MINOR.PATCH` tags and publishes signed APKs only from GitHub Actions.

## [Unreleased]

### Added
- Files live on the desktop: dragging a file onto the desktop from another app's drag (for example a file dragged out of WeChat) copies it into Bellatrix/Desktop and gives it a desktop icon; anything placed in Bellatrix/Desktop shows an icon there, an icon whose file was removed elsewhere goes away, and desktop files show their file-type icon instead of a folder icon.
- The desktop right-click menu now follows macOS Finder: a frosted rounded panel, blue selection highlight, tinted icons and side submenus (Sort By, Clean Up By, Show View Options, Import from iPhone or iPad); the Sort By submenu (None, Snap to Grid, Name, Kind, Date Last Opened/Added/Modified/Created, Size, Tags) sorts the desktop icons for real.
- MiDesk, a macOS-flavoured shell preset: the shipped native-ui defaults and `taskbar.owl` skin give the real Bellatrix taskbar a centered light-glass Dock pill around Start and the pinned apps (its search pill hidden), restyle the Start Menu as a light Spotlight-like panel, open native windows as 82% × 80% floating windows with 16 dp gaps and a light glass title bar whose minimize/resize/close glyphs are colored yellow/green/red like macOS traffic lights, and bind Super shortcuts. `ui.lua` pins the usual MiDesk apps, adding only the ones missing so the stock launcher's three default pins are kept. The same files live in `midisk/` so an existing install can apply them without rebuilding.
- `midesk-light`, now the default theme: a macOS-like light palette, with the legacy XML color scheme defaulting to day mode so the old windows (the file manager among them) render light instead of dark. Tokyo Night stays available as a dark choice.
- A macOS-style top menu bar (`MiDeskTopBar`) overlaid above the window layer: MiDesk and menu labels at the left, Wi-Fi, battery and a live clock at the right, with the Android status bar hidden beneath it (a swipe from the top edge still shows the system shade). Every label opens a light rounded dropdown beneath the bar: the items that map to a launcher action (settings, Linux settings, coding agents, terminal, files, close window) run it, and the rest — cut/copy/paste, full screen, show desktop, minimize, zoom — are shown disabled like an unavailable macOS item. The labels are string resources translated in all five locales.
- The fork installs side-by-side with stock Bellatrix as `com.bellatrixos.midesk` (app name MiDesk): its dynamic-receiver permission and browser suggestion authority are renamed so both packages can be installed at once.
- Third-party apps open in a real floating window: MiDesk starts them as the shell through Shizuku (`am start --windowingMode 5`), which MIUI honours where it silently ignores an app's own freeform request, and a shell start carries no "allow this app to open another" prompt. Without a granted Shizuku it asks once on the first tap and falls back to the in-process start.
- The MiDesk menu is the macOS Apple menu: About This Mac, Settings, Location, App Store, Recent Items (the last apps MiDesk opened), Force Quit, Sleep / Restart… / Shut Down… (confirmed first, run as the shell through Shizuku), Lock Screen and Log Out, with glyphs and shortcut hints like the reference.
- A macOS-style Control Centre opens from the status cluster (Wi-Fi / battery): Wi-Fi, Bluetooth and Focus toggles, the media transport card, Screenshot / Lock / Display quick buttons and brightness and volume sliders. Toggles ordinary apps cannot flip run as the shell through Shizuku.
- The Dock magnifies like the macOS one: dragging a finger or hovering a mouse swells the icons under the pointer and shows the app's name in a bubble above the peak icon (`MagnifyRecyclerView`, which sees every touch — the previous `OnTouchListener` never fired because the items consume their own events).
- Dock icons are 36 dp in landscape with round "running" dots under the open apps, matching the reference Dock.
- The menu bar's right cluster follows the reference: a weather item with its detail panel (place, current, hi/lo and an hourly strip from Open-Meteo), a sound item with a compact volume popover, Wi-Fi, a drawn battery icon with a bolt while charging and the percentage to its right, and the Control Centre button beside it. The brand mark and the Dock's Start icon are the black Xiaomi "mi" logo.
- The Dock no longer clips its magnified icons: the taskbar look rules stop clipping the rounded pill, and the icon list clears clipping on its ancestor chain, so a swollen icon draws above the Dock's edge as in macOS.
- Dock apps are editable: long-press Start (or any Dock icon → "Edit Dock…") opens a checklist of every app; confirm to apply the new pinned set (existing order kept, newly checked appended) — prefs, layout.toml and the visible Dock update together.
- A recent-apps section sits to the right of the Dock icons behind a thin vertical divider: the last four apps MiDesk opened appear there, most recent first; tap to reopen, long-press to drop from the list.
- The hidden Start Menu no longer leaves its search field showing above the navigation bar at startup: the whole Start Menu layout is `GONE` while hidden and becomes visible again when the sheet expands.
- The menu bar's weather item keeps its last successful reading (location, temperature, hi/lo and hourly strip) in shared preferences: the status text and panel show it at launch before the network answers, keep showing it when a refresh fails, and refresh in the background once the cached reading is older than ten minutes.
- The Control Centre stays in sync with the system: the Wi-Fi and Bluetooth rows follow their change broadcasts (a toggle flipped from Settings, a tile or the shell is reflected), and the media card shows the current track (`title — artist`) from the active media session when notification access is granted, updating with metadata and playback changes.

### Improved
- Windows now show which one is active: the focused window keeps its crisp rim and dark title text, while an unfocused window's rim, title text and traffic-light dots fade to grey — the macOS inactive-window look.
- Windows resize from their frame again: drag the left, right or bottom edge (or a bottom corner) like a macOS window, and a double tap on the title bar zooms it (maximise / restore).
- Dragging a window to a screen edge snaps it like macOS: the left or right edge fills that half of the window layer, the top edge maximises it.
- Mission Control: a button in the control centre shows every open window as a thumbnail on a dimmed desktop; click one to bring it to the front (un-minimising it if needed).
- Window switcher: hold Ctrl (or Meta) and tap Tab to walk the open windows in a centred overlay (Shift+Tab goes back); release Ctrl or press Enter to switch, Esc cancels.
- Window opening and closing now match macOS: a new window scales and fades in over 300 ms with a sine ease-in-out, and closing plays the Genie warp to the Dock icon (the same warp as minimising).
- The Dock's name bubbles use the shell's own window names instead of the raw keys: the file manager now reads "Files" (中文「文件」), Settings, Notepad, Browser, Photos, Music, Videos, Installer, Voice and Linux Terminal are named in every language.
- The Dock's context menu is translated in every language (Rearrange, Remove from Dock, Keep in Dock, App Settings) instead of showing untranslated stock text, and the Dock editor ("Edit Dock…") is now a macOS-style rounded sheet: apps listed with icon and name, a blue tick for those shown, and Cancel / Done.
- The menu bar background is fully transparent so the wallpaper shows through behind it (macOS menu-bar glass), while the items keep their dark ink.
- Windows minimise and restore with the macOS Genie effect: the window content is captured and warped into (or out of) its Dock icon along the "lamp" curve ported from the ZenDesktop macOS Minimize Animation sources (450 ms, 32×32 mesh via Canvas.drawBitmapMesh); the real hide/show runs when the warp finishes, with the stock window animation skipped so no second transition plays.
- The control centre's Wi-Fi row uses a drawn fan glyph (two arcs over a dot) instead of a ring character; the glyph is fitted to the icon's shorter side so it never clips.
- The Control Centre wears a liquid-glass surface: clearer translucent gradient fills with a bright white rim, a top sheen and a soft bottom shade (the panel, pills, media card, quick buttons and sliders), the round toggle icons are radial blue glass balls with a light stroke, and the sliders have white glass knobs over a translucent track. The battery percentage in the menu bar sits right beside the battery icon.
- The Control Centre follows the macOS reference layout: a column of glass pills (Wi-Fi with the connected SSID, Bluetooth and Focus, each with a round blue icon), a media card with an album-art tile, now-playing line and transport row beside it, round Screenshot / Lock buttons plus a Display pill, then Display and Sound cards whose sliders carry icons at both ends.
- The menu bar's right cluster follows the same reference: battery percentage, live transfer speed (↓ x KB/s), input-method badge (拼 / En), the drawn battery icon, a drawn Wi-Fi fan, a search button that opens the Start Menu, the drawn two-switch Control Centre icon, and the date + weekday + time.
- Windows are rounded to 16 dp in every orientation; `values-land` used to force `app_window_radius` to 0 dp, which is why landscape windows had square corners.
- The MiDesk debug workflow signs with a stable keystore from repository secrets instead of the per-run Android debug key, so a new build installs as an update over the previous one instead of failing with a signature mismatch.
- The window clips its content to that rounded background (`FloatingLayout.clipToOutline`), so the title bar and file list follow the corner instead of drawing square over a rounded edge.
- That clip is now driven from `look.toml` too: every window container's rule rebuilds its background through `NativeUiLook`, which also sets the outline provider and clip — the path verified to render truly round corners on device, where the constructor's clip alone left them square.
- The traffic-light buttons keep their finger-sized frames (26–38 dp) with the 18 dp dot drawn inside: the look rules now only tint the dot, where they used to shrink every button to 18 dp and made close/minimize easy to miss. The green dot also stays a dot on maximize, like the macOS traffic light.
- Dock magnification now covers the Start button as well and grows past the pill: the Dock row and list no longer clip their children.
- The Apple-menu dropdown has a fixed, comfortable width instead of stretching across half the screen.
- The Control Centre cards are liquid-glass: translucent white with light inner strokes.
- The menu-bar battery icon keeps its 25 × 12 dp size; as a custom `WRAP_CONTENT` view the measure pass had stretched it across the remaining bar width, pushing the percentage, Control Centre button and clock off-screen.
- The three window controls sit at the top-left as small round dots in macOS order — red close, yellow minimize, green zoom: every window's title bar (explorer, settings, image, webapp and the browser frame) leads with them, and `look.toml` paints each as an 18 dp circle in the palette color.
- The Windows-style tray at the bottom right (overflow chevron, tray icons, clock) is hidden; the menu bar's Wi-Fi and battery items open the action center and its clock opens the calendar instead.
- The desktop starts empty: the stock seed (This PC, UiInstaller and UiBrowser icons) no longer appears when the saved list is empty, and none of the home tile widgets (date/weather, system info, terminal, koi pond, owl) are seeded — a fresh install is clean wallpaper behind the Dock; add tiles back from the widget market when wanted.

### Fixed
- `look.toml`'s `[palette]` never loaded: the TOML reader flattens a section's keys to `palette.<name>`, but `NativeUiSpec.parse` only looked for a nested table, so every palette name failed and the color properties of the Dock pill, Start Menu panel and window title bar were dropped. The flattened keys are read now.
- `UIExplorer` opened full-screen even when a `window-rule` asked for `state = "floating"`: it applied window rules only when the window was already floating. Rules are applied on every open now, so the shipped 82% × 80% geometry takes effect.
- A pin made from `ui.lua` updated prefs and `layout.toml` but not the visible taskbar, so a fresh install's Dock stayed at the stock three apps until a restart; `TaskBarStore.changed` now hands the new list to the adapter.
- The control centre's media card showed only one transport glyph: each button was a `MATCH_PARENT` child of the horizontal row, so the first filled the row and pushed the rest off-screen. The three buttons now size to their content, drive the active media session's transport controls (falling back to media keys), and the "Not Playing" area opens the notification-access page when access is missing (or the playing app once it is granted).
- Turning Bluetooth on or off from the control centre did nothing on Android 13+, where apps may no longer flip the adapter; the toggle now runs `svc bluetooth enable|disable` as the shell through Shizuku, like Wi-Fi.
- Only the control-centre glyph in the menu bar opens the control centre now; the Wi-Fi and battery items no longer do.
- The Dock's recent apps (max 3, 52 dp apart) now reuse the pinned icons' own `MagnifyRecyclerView` with a small adapter, so hover/press magnification, the name bubble and the settle-on-exit are identical to the pinned icons and no longer inconsistent. The stock taskbar button background (the grey hover/pressed square selector) is removed from the Dock's item layout itself, so hovering or pressing a pinned icon never draws a highlight tile, not even for a frame; only the icon swells. (The pinned icons' peak is also detected by the item's bounds so the name bubble appears the moment the pointer enters the item.)
- The Dock's divider and recent-apps section vanished once the Dock held many pinned apps: the pinned list's wrap_content measurement ate the whole pill and left the recents row zero width. The list is now capped to the room the pill leaves and the recents row gets its exact icon width, so both always stay visible. The transport buttons in the control centre's media card are equal thirds with a single line each, so the next-track glyph no longer wraps.
- The Dock's divider and recent-apps section could stay missing after the activity was recreated: the section now looks its views up from the current activity and re-attaches on every resume, so the icons and divider come back as soon as a recent app exists.

## [3.4.27] - 2026-12-19

### Added
- Deep DevCheck-level Android hardware and telemetry collector (`DeviceInfo.kt`) reading SoC model/architecture/cluster topology/per-policy `cpufreq` and `time_in_state`, EGL/GLES/Vulkan/Adreno GPU stats, memory and ZRAM, storage volumes and `StorageStatsManager`, full battery power/current/voltage/watts/charge/design-capacity/cycle/Doze telemetry, `PowerManager` thermal status/headroom and host thermal zones, `TrafficStats`/Wi-Fi/cellular/interface network details, display modes/HDR/DPI, OS/SELinux/Treble/Widevine DRM, sensors, cameras, audio devices, and media codecs.
- `bellatrix sysinfo [section]` CLI command returning structured JSON for `all`, `system`, `cpu`, `gpu`, `memory`, `storage`, `battery`, `thermal`, `network`, `display`, `sensors`, `cameras`, `audio`, and `codecs`.
- Enriched `bellatrix battery` output with live `current`, `currentAvg`, `watts`, `chargeCounter`, `energyCounter`, `designCapacity`, `chargeTime`, `maxCurrent`, `maxVoltage`, `scale`, `present`, `doze`, and `interactive` while preserving all existing fields.
- Live guest `/sys/class/{power_supply,thermal,hwmon,net,kgsl}` trees and `/run/user/0/bellatrix/{sysinfo.json,net_dev}` snapshots maintained by `ProcShim` while active.

### Improved
- `ProcShim` now drives `/proc/stat` monotonically from real per-policy `cpufreq/stats/time_in_state` deltas (with `ownCpuTicks()` fallback), computes real 1m/5m/15m EWMA `/proc/loadavg` and task counts, reflects deep sleep in `/proc/uptime`, populates `/proc/vmstat` from live `/proc/meminfo`, and binds a `TrafficStats`-backed `/proc/net/dev` when SELinux hides the host file.

## [3.4.26] - 2026-12-19

### Fixed
- Physical keyboard letters and digits did not reach the built-in Terminal or Coding Agents (Claude Code) windows: ordinary keys went to the activity's view hierarchy, and a Linux window's key listener only receives them while its own root view holds Android's focus, which the home screen keeps. Only Ctrl+letter combos arrived, through the shortcut callback. Keys now go to the Linux window in front (or the active terminal tile on home) unless one of the launcher's own text fields has them, and Meta shortcuts, Back, volume and gamepad keys stay as they were.
- Tapping a terminal window did not bring up the soft keyboard or its key bar: the tap only counted on the row of the client's text cursor, but the client reports where that cursor is only after it receives the keyboard focus the tap was meant to give it. A tap anywhere in a terminal now raises the keyboard (and a non-terminal client that has text input on but reports no cursor does too), and the keyboard request is asked again once if Android drops the first one made in the same frame as the tap.

## [3.4.25] - 2026-12-14

### Fixed
- The key bar over the soft keyboard sometimes took no presses at all, typically once another Linux window had been closed or hidden: every window's bar read one shared keyboard bridge, and a window going away cleared it for all of them, so the windows still open kept drawing keys that highlighted nothing and typed nothing until some other window put a bridge back (opening a terminal was the usual way out). Each window now puts its own bridge in and takes only that one out, so the window under it keeps its keys; a bar left with nothing behind it still lights up and takes the touch instead of letting a press click through into the window below.

## [3.4.24] - 2026-12-12

### Fixed
- Guest screen sharing still showed black on 3.4.23: the hardware encoder ran at panel size, which fails `configure` outright on encoders that top out below a tall phone panel, so no packet was ever written. The encoder and its `AUTO_MIRROR` virtual display now run at the guest's announced scaled size (mod-16), the same combination the official Discord mobile client's screen capturer uses.

## [3.4.23] - 2026-12-12

### Fixed
- Guest screen sharing stayed black when the hardware encoder path failed and the guest retried in CPU mode: the recording-prompt gate (once a minute) was never reset between sessions, so the retry's prompt could not appear for up to a minute and the share was stopped first. A withdrawn request now resets the gate. The CPU (raw) capture also mirrors the display with `AUTO_MIRROR` now, like the encoder path, instead of capturing a private black display on Android 14+.

## [3.4.22] - 2026-12-12

### Fixed
- Guest screen sharing still showed black to viewers on 3.4.21: without `AUTO_MIRROR` the virtual display no longer mirrors the default display on Android 14+, so the encoder received empty frames. The mirror and the hardware encoder now both run at panel size (the one combination that cannot mismatch), with the guest's bitrate scaled by the pixel ratio.

## [3.4.21] - 2026-12-12

### Fixed
- Guest screen sharing still showed black to viewers: the virtual display was created with `AUTO_MIRROR`, which ignores the requested size and mirrors at panel size into an encoder surface configured smaller, so the hardware encoder received mismatched frames. The display is now created at exactly the encoder's size (flag 0), so the system scales the mirror into it.

## [3.4.20] - 2026-12-12

### Fixed
- Guest screen sharing showed black to viewers: the virtual display was created with `AUTO_MIRROR`, which ignores the requested size and mirrors at panel size into an encoder surface configured smaller, so the hardware encoder received mismatched frames. The virtual display is now created at exactly the encoder's size (the size the guest requested, falling back to a fitted box), the mirror is scaled into it by the system, and `screen-status.txt` reports the running size and frame rate.

## [3.4.18] - 2026-12-12

### Fixed
- Crash on the taskbar (`IndexOutOfBoundsException: Inconsistency detected. Invalid view holder
  adapter position` in `taskBarAppList`): editing `~/.config/bellatrix/taskbar/layout.toml`
  while Bellatrix was running cleared and refilled the taskbar pins list behind the adapter's
  back, with no notify — RecyclerView then laid out holders against positions that no longer
  existed. Layout edits now replace the pins through the adapter (`replaceAll`, with a notify,
  main-thread only), while the pre-attach initial load keeps refilling the list directly.

## [3.4.17] - 2026-12-12

### Added
- Screen sharing gains a CPU mode: a guest request can now carry `cpu@<width>x<height>` instead of the GPU encoder, in which case the mirror writes packed RGBA frames at that size for the guest to encode itself. Same consent prompt, FIFOs and stop behaviour; the choice exists so the two encoders can be compared on the same device.

## [3.4.16] - 2026-12-12

### Added
- A full privacy policy in this repository (`PRIVACY_POLICY.md`). Settings → Privacy now opens
  it (the button previously pointed at a `windows-ui/Bellatrix` fork path), and the Privacy page
  gains a "Screen & microphone capture" card deep-linking to the capture section — guest screen
  sharing (`screen-share.request`, Android's recording prompt, the local FIFOs and every stop
  path), the microphone paths and their foreground-service types stay spelled out there and in
  the README, with Altair named and linked to its repository
  (`Zaineedyou/RustCord-arm64`, upstream `VRonGitHub/RustCord`).

### Changed
- Settings → PC Update's star section now reads in English in the default strings
  ("Give the Repo a Star" / "Support Bellatrix by starring it on GitHub"; it was Indonesian).
- Settings → About now follows the Windows 11 About layout: Device name, Processor, Installed
  RAM, Device ID, Product ID, System type and Pen and touch under Device specifications, then
  Edition, Version, Installed on and OS build under Bellatrix specifications — all read live
  from Android the way a system monitor would (device name from Settings, the CPU model from
  `/proc/cpuinfo` with core count and top clock, total RAM, `ANDROID_ID` as Device ID, the ROM
  build ID as Product ID, attached touchscreen/stylus input devices, and the package's first
  install time). The Version and Build rows show the real package version/version code instead
  of the stale static `app_ui_version` string (3.4.7).

### Fixed
- Mouse pointer speed slider did nothing: its card wrapped a plain `ProgressBar` (not draggable)
  and set no listener. It is now a real `SeekBar` card that writes Android's `pointer_speed`
  setting, asking for the `WRITE_SETTINGS` grant through Android's "Modify system settings"
  screen the first time the slider moves and applying the pending value on return.
- The taskbar Coding Agents popup (Widget Center) popped in all at once: it relied on a window
  animation. Its content now animates in on show (slide + fade, like the Action Center popup),
  every time it is reopened, and the enter animation starts from alpha 0 over a longer duration.

### Removed
- Advertising is gone: the Google Mobile Ads and User Messaging Platform SDKs, the Start Menu
  native-ad slot and its loader/consent code, and the `AD_ID` / `ACCESS_ADSERVICES_*`
  permissions were removed. There is no advertising or analytics SDK in the app any more.

### Documentation
- README's Privacy section rewritten to match the code: Altair named with its repository
  (`Zaineedyou/RustCord-arm64`, upstream `VRonGitHub/RustCord`), guest screen sharing stated as
  Android 9+ with its real consent/re-ask behaviour and FIFO limits, and every manifest
  permission explained (the ad slot it once disclosed has since been removed entirely — see
  Removed above). Stale
  claims fixed across the README (Kotlin 2.4.21, PC Update button states and Shizuku-only shell,
  signing-secret fallback on fork PRs), `THIRD_PARTY.md`/`NOTICE` (Kotlin vs coroutines versions,
  font paths, uber-apk-signer not used by CI, in-app Licenses screen scope), `AGENTS.md`
  (no `docs/` tree, jniLibs committed, both modules JVM 17, no hardcoded-text test), the release
  workflow's Android version (API 26), widget docs (launcher OWL level 25, dictation recognizer
  fallback, `android.sim` permission wording, drawer `dot` not level-gated), native-ui docs
  (three files, `keys.toml` path) and the Kotlin comments that contradicted their code
  (screen-share privacy header, AudioBridge prompt/PulseAudio notes, Start Menu ad binding).

## [3.4.15] - 2026-12-12

### Fixed
- Guest screen sharing showed black to viewers and re-asked for the recording prompt every few seconds: the hardware encoder was configured at the panel's native size, which many encoders refuse, so the capture service died before writing a frame and the bridge kept re-prompting. The encoder now gets the size fitted into a 1080p box with profile fallbacks, failures are reported in `screen-status.txt`, and the bridge backs off after a failure instead of re-asking.

## [3.4.14] - 2026-12-12

### Fixed
- Guest screen sharing stopped a second in: `screen.fifo` and `screen-audio.fifo` were never created as FIFOs, so the writers created plain files and the guest reader saw instant EOF. Both are now `mkfifo`'d (a stale plain file is replaced) before being opened.

## [3.4.13] - 2026-12-12

### Changed
- Guest screen sharing now encodes on the GPU: the mirror feeds a MediaCodec H.264 encoder surface directly (no frame copies through the CPU), the guest receives finished packets, and its bitrate/keyframe requests are applied live through `screen-ctrl.txt`. This pairs with full-rate mirrors on high-refresh displays.

## [3.4.12] - 2026-12-12

### Fixed
- Guest screen sharing was choppy and silent: the mirror writing was throttled to 20 fps and carried no audio. Frames now go to `screen.fifo` at display rate (downscaled to at most 1080p tall / 1920 wide so the pipe keeps up), and the screen's system audio — games, video players — is written alongside into `screen-audio.fifo` (s16le stereo 48 kHz) off the same projection, for guests that ask for share audio.

## [3.4.11] - 2026-12-11

### Added
- Guest screen sharing: when a Linux app asks for the screen (`screen-share.request` in the runtime dir), Bellatrix now shows the system's recording prompt and, on yes, mirrors the phone screen into `screen.fifo` (packed RGBA frames, header + pixels) for the guest to capture as its Go Live source. Removing the request stops the capture; a refusal is left in `screen-status.txt` for the guest to report.

## [3.4.10] - 2026-12-10

### Fixed
- A guest in a voice call went silent as soon as another app was opened: Android silences microphone capture for apps with no visible activity, and Bellatrix's foreground service only carried the `specialUse` type. `LinuxService` now also declares and, when the microphone permission is granted, starts with the `microphone` foreground service type (falling back to `specialUse` alone when the typed call is rejected), and the audio bridge adds that type when guest recording starts — so the microphone keeps delivering while Bellatrix is in the background.

## [3.4.9] - 2026-12-10

### Fixed
- The action center popup (wifi, volume and battery in the taskbar corner) could get stuck open: pressing its button again while the closing animation was still running lost the animation's completion callback, the popup's dismissing flag stayed set, and every later attempt to close it did nothing while the popup kept focus and swallowed touches meant for everything else. Showing the popup again now supersedes a dismiss still in flight, and a missing exit animation runs the close immediately instead of pending it forever.

## [3.4.8] - 2026-12-09

### Fixed
- A Linux window took only one finger: `LinuxWindowInputView` kept a single active pointer and swallowed every later one, so a game touch overlay could not hold its stick while a second finger jumped or turned the camera, and `wl_touch` clients never saw more than one touch at a time. Each pointer id now carries its own press, move and release state (its hit surface, touch-vs-click routing, long-press timer and tap detection) and fingers are tracked in parallel; mouse input is unchanged.

## [3.4.7] - 2026-11-30

### Changed
- The tab tray is laid out as Firefox for Android's own (Fenix's `TabGridItem`): 202dp cards with a 1dp outline and 8dp corners; a header with the site's icon, the title fading out at its end and a close button; a divider; and the picture of the page under it. The selected tab has a 4dp violet outline at 12dp. The tab row on top has its own darker bar.
- The cards show a picture of the page, taken like Firefox's once a page has loaded and when the tray opens. Only the tab on screen can be pictured, so a tab that was never shown shows its site's name until it is.
- The cards show the site's icon, fetched from the site's own `/favicon.ico`.
- "N trackers blocked" is shown under the cards and on the new-tab home, counted from the engine's own blocking events and kept across restarts. It is hidden until something has been blocked.
- The tray has Firefox's pill at the bottom left: a search that narrows the cards to the tabs whose title or address has the text, and a menu with New tab and Close all tabs.
- The new-tab home and the tab tray follow the theme: Firefox for Android's dark palette, or its light one when the system is light (they were dark only).

### Added
- `THIRD_PARTY.md` lists every third-party component with its version, source and license (GeckoView and Firefox for Android under the MPL 2.0, the Linux subsystem, libraries, fonts, icons, what is downloaded at run time and the Google SDKs), and `NOTICE` carries the attributions, including Mozilla's trademark notice.
- Settings -> Licenses gains GeckoView, Firefox for Android and Glide.

### Documentation
- The README's "Important" box is removed. The rule that releases come only from GitHub Actions stays under "Release process", and the license section links `THIRD_PARTY.md` and `NOTICE`.

## [3.4.6] - 2026-11-29

### Changed
- The Browser's download popup is now a Chrome-style card under the toolbar: "1 download complete", the size, the site it came from and an Open button that opens the file. It does not block the page and goes away on its own. The download button keeps its state and its list.
- Press-and-hold on a page is a Chrome-style menu: a rounded card with the target's title on top, then plain rows. Images offer Open image in new tab, Preview image (a panel rising from the bottom over the dimmed page, as in Chrome: the image's name and size in pixels, its site, a button that opens it in a tab and a close button; dragging the header down closes it), Copy image, Download image, Search image with Google Lens and Share image; links offer Open in new tab, Copy link address, Download link and Share link; videos and sounds offer Open in new tab, Download, Copy address and Share.
- A picture saved from a page whose address says nothing (Google's thumbnails are just "images") is named after its own title or description instead of "images".
- A new tab opens on a Firefox-style home: the dark blue gradient, the Firefox name and logo and top sites as round tiles (Google and Wikipedia to begin with; the last tile adds one, press and hold removes one). The address bar stays empty there.
- The tab list button opens a Firefox-style tab tray: a grid of cards with the open tabs, a close button on each, the selected one outlined, and a "+" button for a new tab. The private and synced-tabs buttons are drawn as in Firefox but dimmed: this browser has neither.

### Fixed
- Downloads in the Browser. A file now goes into Downloads through MediaStore (no "All files access" needed), then the File API, then Android's DownloadManager, so a download no longer fails silently. It is announced by the Chrome-style card and a system notification, and errors are logged under "Downloader".
- "Save image as" did nothing; it now saves the image. Press-and-hold on a video or a sound now offers Save as.
- The download button disappeared after the first download started, so the popup had nothing to open under.
- Downloads with no file extension in their address, such as an image saved from a Google search, were saved as `images.bin`. The file is now named by what it is, read from its first bytes (jpg, png, gif, webp, mp4, webm, mp3, ogg, pdf, zip...).
- The resize (maximize) button did nothing in a Linux window. Maximising and restoring is now done by the Linux window itself: the title bar's button, a drag on the title bar and a window rule all go through the same code, which fills the window layer and later puts the window back where it was. A `look.toml` `[[window-rule]]` `state` only sets how a window opens: it used to be forced again on every press, so a `floating` rule put a maximised window straight back. Owl apps opened in a window never handed their resize listener to the window, so the button changed nothing there either.
- The app inside a Linux window did not grow when the window was maximized: its input area and visible height kept the old size. They now follow the window whenever it is maximized, restored or resized.
- "Open in new tab" (links, images, videos) loaded the address over the tab that was open. It now opens a new tab.
- "Copy image" closed the app with nothing in the log. The clip it put on the clipboard contained itself, so writing it recursed until the app died. The image is now written off the main thread, the clip no longer contains itself, and a failure is logged under "CopyImage".

## [3.4.4] - 2026-11-28

### Fixed

- Downloads in the Browser. A video (or any file from a site that checks cookies or the referrer) could come out as a `.bin` file with nothing in it, or not at all: the file was asked for a second time by Android's DownloadManager, without what the page had sent. The file Firefox's engine already fetched is now saved as it is, with its type's extension when the name has none, and a name that is taken gets "(1)", "(2)" instead of being replaced.
- The Browser's page still stayed drawn on the desktop after the window was minimised and the phone's recent apps were opened and closed: the fix in 3.4.3, making the page inactive, was not enough. Gecko draws into a SurfaceView, which the system shows again with the launcher's window even though the minimised window above it had hidden it. The minimised window's page is now also let go of by its view, and taken back when the window comes back (the page keeps its place: it is not reloaded).

## [3.4.3] - 2026-11-28

### Added

- Notifications that take a reply. `bellatrix notify --reply <title> [text]` posts the notification with a Reply button, as a messaging app's has, and waits up to 110 seconds for what the user types, which it prints as `{"reply": "..."}`, so an agent or a script in Linux can ask a question and read the answer. It exits 1 when the notification is dismissed or not answered, and 3 when the launcher may not post notifications, as `notify` does. The agents' `AGENTS.md` in the phone's Linux tells them about it.

### Fixed

- The Browser now shows its download popup, and the download button changes, when a download finishes or fails, as the web apps already did. The Browser passed none of them to the downloader, so a file still arrived in the phone's Download folder but with nothing to say so.
- The Browser's page no longer stays drawn on the desktop after the window is minimised and the phone's recent apps are opened and closed. A page now stops drawing (Gecko's inactive state) while its window is minimised, in the background, or on a tab that is not in front, and draws again when it comes back.

## [3.4.2] - 2026-11-28

### Changed

- Links that open a new window (a link with "open in a new tab", or a page's own `window.open`) now open in a new tab, as in Firefox, instead of replacing the page you were on. Sign-in windows still open over the page that asked for them.

## [3.4.1] - 2026-11-28

### Fixed

- The Browser no longer closes when you press the Extensions button (or open any menu, switch or checkbox that uses the app libraries' own drawables). Fifteen drawables copied from the app libraries had lost their images in the decompile (`@null` in place of the picture), so Android refused to draw the switch and crashed with "`<item>` tag requires a 'drawable' attribute". The broken copies are gone and the libraries' own drawables are used again.

## [3.4.0] - 2026-11-28

### Added

- Firefox add-ons in the Browser. Install them from addons.mozilla.org with "Add to Firefox" (the page asks which permissions the add-on wants first), then use them from the new Extensions button next to the menu: it lists each add-on and opens its popup. "Manage extensions" turns add-ons on or off, opens their options and removes them, and "Find more add-ons" opens addons.mozilla.org. Add-ons run in their own process, as in Firefox for Android, and stay installed across restarts, and the pages they open or close in tabs work.
- "Add-ons" in the Browser's menu, and a "List all tabs" button at the end of the tab strip, as in Firefox.

### Changed

- The Browser looks like Firefox instead of Chrome: rounded tabs on the window frame, a rounded address bar with a lock (https), an "i" (http) or a magnifier, flat toolbar buttons with Firefox's own colours in light and dark, and the hamburger menu. The address bar keeps "www." and "http://" as Firefox does, and the menu says "About UiFirefox" and "Search or enter address".

### Fixed

- The Browser no longer closes when you open Site settings (or any other list dialog or snackbar). Four layouts copied from the app libraries had lost the "$" in the name of a class nested in another one, so Android could not find `AlertController_RecycleListView` and crashed (`ClassNotFoundException`). They are named correctly again.

## [3.3.2] - 2026-11-27

### Changed

- The Browser is now called UiFirefox, with the Firefox logo, in the start menu, on the desktop and in the taskbar. It still said UiChrome with Chrome's logo after the move to Firefox's engine.

### Fixed

- Linux apps open again after the Browser has been used. Firefox's engine runs in processes of its own (content, GPU, network and more), and Android started a whole launcher runtime in each of them. Each one took over the Wayland socket, so Linux apps, terminals and coding agents opened nothing, with no message, until Reload. Only the launcher's main process starts the runtime now.

## [3.3.0] - 2026-11-27

### Added

- Site permissions. A site that asks for your location, notifications, permanent storage, camera or microphone now shows an Allow / Block question, and Bellatrix remembers the answer for that site. Site settings in the Browser and web app menus lists the saved answers so you can change or forget them, and clears the cache or the cookies and site data (which signs you out of every site).
- Sign-in popups. A site's "Sign in with Google" window now opens over the page that asked for it and closes itself when done, so the Google account chooser works and you pick an account instead of typing it. Other links that open a new window still load in the same tab.
- Your phone's password manager can now offer a saved account on sign-in forms, once an autofill service is chosen in Android Settings.
- A cache switch for web apps in Site settings. With it off, every load and reload of the page goes to the network.

### Changed

- Web apps now run on Firefox's engine (GeckoView) like the Browser, instead of Android's WebView. File choosers, downloads (including blob and data downloads), alerts, full screen video and Find in page work as in the Browser. A web app can now use the camera and microphone once you allow it for the site; before, they were always refused.
- Text zoom in a web app now follows the engine-wide setting, so the last window you set wins.

### Removed

- Printing from web apps, until the Firefox engine's PDF output is wired to Android's print dialog (the Browser lost it in 3.2.0).
- In web apps: the page's own icon as the window icon, the page scale setting, and the cache-first mode that WebView offered. The icon you gave the app and its zoom still apply.

### Fixed

- The release build compiles again: the page finder was typed for the Browser's engine only and failed when a web app used it.

## [3.2.0] - 2026-11-27

### Changed

- The Browser now runs on Firefox's engine (GeckoView) instead of Android's WebView, so pages no longer depend on the phone's System WebView version. It still presents itself as a desktop browser. Alerts, confirms, text boxes, drop-down lists and file choosers are drawn by the app; links that open a new window load in the same tab.
- Bellatrix now needs Android 8 or newer (GeckoView's own minimum since Firefox 145). The APK is larger by the size of the engine.
- Text zoom in the Browser now follows the Browser's setting for every tab at once.

### Removed

- Printing from the Browser, until the Firefox engine's PDF output is wired to Android's print dialog. Web apps still print.

## [3.1.3] - 2026-11-26

### Changed

- The app icon is now the Bellatrix logo (chevron and bar) on the dark background, with a monochrome layer so Android 13+ themed icons work.

### Fixed

- The release build compiles again: a stray closing brace in the Explorer ended its class early, and `$EDITOR` in the Linux agent notes was read as a Kotlin variable.

## [3.1.2] - 2026-11-26

### Changed

- The editor is nano. Edit in the Explorer's menu, opening a text file in the Explorer or Files, the Editor entry and `$EDITOR` in Linux (`git commit` and the like) all open `nano` in a terminal window. The built-in touch editor (Editor window, Explorer editor, "Open in micro") is removed. nano is installed in Linux (new installs with the other packages, existing ones by an optional step the next time Linux updates); micro stays installed if you have it.

### Fixed

- Updating from PC Update shows its progress. Download & Install now fills the bar in the page header and the line under the version says "Downloading 45%", instead of only a thin bar sliding back and forth. The APK is streamed to a file in chunks, so the percent comes from the real download size (it says "Downloading…" if GitHub doesn't give one), and a half download is never handed to Android's installer.
- A failed update download or install now says so in a message, instead of the page quietly going back to normal.
- Download & Install says why it opened a screen when "Install unknown apps" isn't allowed yet: a message asks you to allow it and tap Download & Install again.
- Settings → Privacy and Permissions have more room between a card's title and its text, and between the permission cards.
- Pictures you add under Background → Images now appear in the same row as the two default wallpapers, before the add button, instead of in a second row underneath. The row scrolls sideways when there are many.
- Home icons no longer swap, double or vanish by themselves. The icon list claimed stable item ids but never gave any, so every icon had the same id and RecyclerView could hand one icon's view to another position without rebinding it.
- Home's grid no longer rearranges itself. Fitting the cells to the screen could run before home was measured (a 1 x 1 grid), closing every gap between icons and saving that; it now waits for a real size. Turning auto-arrange off now fits the cells to the grid home actually uses, and a drop on a stale cell after the phone turned no longer swaps the wrong icons or crashes.
- Pinning an app that is already on home no longer adds a second icon, which made removing either one remove both.
- Back on the home with nothing open no longer closes the launcher. It used to ask "Press again to exit" and then finish the home, which Android restarted at once: the launcher blinked and came back, and everything running (coding agents, Linux) was gone. Back at the bottom of the home now does nothing.
- The Browser no longer crashes with "Can not perform this action after onSaveInstanceState" when a tab opens just as the window is being saved or closed. Showing, hiding and closing tabs now tolerates that, since tabs are rebuilt anyway.

## [3.1.1] - 2026-11-26

### Fixed

- The power button in the Start Menu opens its menu again: Settings, Shut down, Reload and Install updates. Its click did nothing. Shut down stops Linux and closes the launcher, Reload restarts it, and Install updates opens PC Update.
- Folders in the Explorer show the folder icon again. The icon grid and the details list picked an icon from the file name's extension only, so every folder showed the blank page icon.
- A Linux GUI app such as Vesktop is its own taskbar and Recents entry, with its own icon, instead of sharing the Terminal button. Tapping Terminal used to focus the Vesktop window, so the two could not be open together; now Terminal opens and focuses only terminals, as it already did around coding agents.

## [3.1.0] - 2026-11-26

### Added

- Microphone for Linux apps: PulseAudio's default source is now the phone's microphone ("Microphone"), so voice chat and recording apps in Linux hear you. The microphone runs only while something in Linux records from it (the Android indicator shows then), and uses Android's echo cancelling. It needs the launcher's microphone permission (Settings → Permissions); without it Linux gets silence. `cat /tmp/mic-status.txt` says what it is doing.

### Fixed

- Cliamp opens and plays instead of closing at once. It plays through ALSA and the system had only PulseAudio, so it found no output device and quit. A new optional step ("Connecting ALSA apps to the sound server") installs ALSA's PulseAudio plugin and makes it ALSA's default device in `/etc/asound.conf`; it runs by itself the first time Cliamp is opened. A Cliamp that stops with an error now keeps its window open with the error, instead of vanishing.

## [3.0.2] - 2026-11-26

### Fixed

- Linux sound: the audio track holds 150 ms instead of 100, its thread runs at audio priority, and a read of the pipe that ends inside a sample no longer loses its last bytes.

### Added

- `/tmp/audio-stats.txt` in Linux says what the audio bridge saw in the last two seconds (pipe backlog, waits on PulseAudio, track underruns), for finding where sound breaks up: `cat /tmp/audio-stats.txt` while it does.

## [3.0.1] - 2026-11-26

### Added

- Settings → Personalize → Font: pick the font of the launcher's text and widgets from Android's own or a font file (TTF, OTF, TTC) you add. It is kept in the launcher, needs no Linux, and is written as `font = "file:<name>"` in style.toml.
- `bellatrix apps` in Linux lists what is on home as JSON: the desktop's icons and the taskbar's pinned apps, in the order shown, with their package and the phone's name for the app, and the path of home's layout file. Coding agents can read it; AGENTS.md tells them.

## [3.0.0] - 2026-11-26

### Added

- PC Update now downloads and installs the new release inside the launcher: the main button is **Download & Install**, which fetches the release's APK and hands it to Android's installer (Android asks once to allow installs from Bellatrix). "Buka di Chrome" stays as the fallback beside it, and the shell install through Shizuku/Sui or root is unchanged. A release without an APK still opens its GitHub page.
- Settings → Personalize → Background shows every picture or video you add as a preview under Images, after the two default ones. Tap one to use it, hold it to remove it. It appears as soon as the file is saved.
- `/root/RICING.md` in the Linux system: a map of every file that can be edited to change the launcher (widgets, `style.toml`, home and taskbar layouts, native-ui `look.toml`, `ui.lua` and `keys.toml`, themes and backgrounds, the terminal and tool configs), which ones must not be edited, and the rules that keep an edit from breaking anything. AGENTS.md and CLAUDE.md point to it. It is seeded like the other defaults: updated while unchanged, never brought back once deleted.

### Fixed

- The version shown in Settings → System → About and at the top of PC Update now follows the release (it was stuck at 2.9.18).
- Home's wallpaper is now Android's own wallpaper showing through the transparent window, always. The launcher no longer paints `WallpaperManager.getDrawable()` over it, which showed the default wallpaper on Android 13 and threw on Android 14 and later; Android's documentation says to use the window's wallpaper flag instead.
- Deleting a file from the desktop now deletes it and closes the progress dialog. It called a class that does not exist, so nothing was deleted and the dialog stayed open.

## [2.9.56] - 2026-11-26

### Added

- PC Update has Check and Update buttons for the Linux system. Check looks for updated packages and tools now; Update runs `xbps-install -Suy` for the system's packages, then upgrades the tools mise installed and the coding agents, and checks again. The "System updates" card shows what is happening (updating, checking, how many are waiting, up to date, or why it failed) and opens a drop-down listing every package and tool waiting. The buttons are greyed while a job runs, and Update while nothing is waiting. Until now the update job existed but nothing started it, and the card only reopened the desktop.

## [2.9.55] - 2026-11-26

### Fixed

- Opening a JavaScript file in Explorer's editor no longer crashes. Code is now coloured only on the lines in view (plus a screenful either side) instead of every token in the file, and minified files and files over 250,000 characters open in a plain, wrapped mode without colours or line numbers, because one very wide line stalled and crashed drawing. Files over 1 MB go to another app instead of an edit field.
- Folders Explorer could not tell from files (it showed them with a file icon and sent them to the editor, which gave up and opened a system chooser) are now recognised: an entry that is neither a file nor a folder to `stat` but can be listed is a folder. Tapping anything that is not a regular file now opens it as a folder instead of as data.

## [2.9.54] - 2026-11-25

### Changed

- Explorer's editor now covers the whole Explorer window below its title bar instead of half of it, and gives the window back on close.
- Explorer opens files like a file manager does, by what they are: videos, music and photos in their apps; text and code in the editor; documents, archives, packages, fonts and databases in whichever app takes them; a file with an extension nobody knows is looked into, and text goes to the editor. `.html`, `.htm` and `.svg` open in the editor too ("Open with" still shows them in a browser).
- The editor colours code for its language (Kotlin, Java, Gradle, JavaScript, TypeScript, Python, C, C++, C#, Go, Rust, PHP, Ruby, shell, SQL, Lua, Swift, Dart, CSS, JSON, HTML/XML, YAML, config files, Markdown, diffs), by extension or, for a file without a known name, by its first line (a `#!` line, `<?xml`, `{`). Code is shown unwrapped with line numbers and prose is wrapped; a Wrap button switches between them. Colours follow light and dark mode. Files over 120,000 characters stay plain so typing stays smooth.

## [2.9.53] - 2026-11-25

### Added

- Explorer has its own editor, inside its window: opening a file in Explorer shows it in the file area (back arrow, name with a dot while unsaved, Save, Ctrl+S, Esc), and going to another folder, or opening another file, asks first when there are unsaved changes. Any extension opens as text, with line endings, a UTF-8 byte order mark and a non-UTF-8 encoding kept so saving rewrites nothing that was not edited. Files that are not text or are over 2 MB go to the system's apps instead. "Edit" in an item's menu opens any file this way.

### Changed

- Opening a text file or `.txt` from Explorer no longer goes to Notepad or the separate editor activity. Videos, music, photos, `.htm`, `.html` and `.svg` still open in their own apps.

## [2.9.52] - 2026-11-25

### Fixed

- Tapping a file or folder in Explorer opens it. The listener behind a tap was a stub that did nothing, so only the long-press menu's Open worked.
- Text files and configs without an extension that Explorer opens now open in Notepad's window, which edits and saves in place, instead of the separate full-screen editor (which also needs the Linux runtime and closes without it).

## [2.9.51] - 2026-11-25

### Fixed

- The on-screen keyboard now appears when you tap a text field in Chromium and Electron apps such as Vesktop. They turn text input on but report an empty cursor rectangle, which Bellatrix read as "no text cursor"; a tap anywhere in a window with text input on now counts as a tap on text. Terminals that report a real cursor row behave as before.
- Bellatrix now answers every text-input commit with `done`, as `zwp_text_input_v3` requires and Chromium waits for, and no longer drops a cursor rectangle sent before `enable`.

## [2.9.50] - 2026-11-25

### Fixed

- Music and Photos no longer open with "Failed to open file" / "File not found". Opening an app with no file reached the window as an empty path, and Music tried to play it and Photos looked for it. An empty extra now means no file.
- Explorer's long-press menus work: on an icon (Open, Edit, Open with, Cut, Copy, Paste, Rename, Delete, Share, Select all) and on empty space (New folder, Paste, Select all). The operations behind them were already ported, but both menus were empty stubs, so Explorer could only browse.

## [2.9.49] - 2026-11-25

### Changed

- Home's icons now fill down the first column from the top left, then continue at the top of the next column. A new app takes the first empty cell in that order. Saved layouts are packed once (same order, gaps closed) so they start at the top left.

- Opening Terminal (or a Linux app) before Linux is installed now asks "Install Linux?" in a liquid glass card with Install / Not now, instead of jumping into Settings. The card blurs what is behind it (Android 12+), lights its edge with a shader that follows the phone's tilt and your finger (Android 13+), and springs in and out.
- The app icon is now a gas-giant planet, centre-cropped 1:1 from the supplied artwork, as an adaptive icon plus sharp legacy icons.

### Fixed

- Long-pressing an icon on home always opens its menu. The icon's drag now starts from that long press instead of racing it on a separate timer that could cancel the menu, and moving an icon no longer leaves the rearrange flag on, which made every long press on home and the taskbar do nothing.
- Turning the phone no longer scrambles home: the icon list keeps its order and only re-wraps, empty cells are rebuilt for the new screen on every layout change, and gaps close up first when the new orientation has fewer cells so no icon ends up off screen.
- Floating windows follow the screen when the phone turns. The screen size is measured again whenever the window layer changes, open floating windows are scaled to the new shape, and a window can no longer be sized or placed past the taskbar.
- Home's desktop icons open, long-press and drag again. The page-swipe handler added in 2.9.47 sat on a full-size Compose layer over the desktop and swallowed every touch before the icons saw it; sideways page swipes are now read from the native desktop without consuming the touch.

## [2.9.48] - 2026-11-24

### Added

- The drawer and home tile menus have **Open in window**. Owl apps and guest Linux apps open in Bellatrix's own resizeable window layer with title bar, taskbar entry and normal lifecycle; Android apps ask the system for a freeform window. Widgets can offer the same action with `appAction("window", key)` (owl 25).
- Linux app discovery also reads `/usr/local/share/applications`, Flatpak exports, and AppImages in `~/Applications`, `~/Downloads` and `/opt`, so an installed Vesktop appears in the drawer and can be pinned to home. Electron/Chromium guest apps get Wayland flags and a `Path=` working directory when their desktop entry needs one.

### Fixed

- A second tap on an already-open Linux app focuses its in-home window instead of trying to bring forward a task that doesn't exist.
- Guest windows follow `look.toml` window rules like other app windows, and keep their title, resize and close controls for GUI apps as well as terminals.

## [2.9.47] - 2026-11-24

### Added

- Global key chords are configured in `~/.config/bellatrix/native-ui/keys.toml`: bind Super, Ctrl, Alt and Shift combinations to Terminal, Files, Settings, Linux settings, Coding Agents, Voice or close-window. A bare key is never bound, so typing is untouched.
- `look.toml` now accepts `[[window-rule]]` blocks to set gaps, size and floating/maximized state for Bellatrix's own app windows.
- Home has workspaces again: `[[page]]` blocks in `layout.toml` are separate pages, swipe sideways on home to change page, and `page:` in an owl file places its tile. Saved layouts from the one-page version keep working.

### Fixed

- Music, video and Photos now understand guest paths, the Android paths behind them and content Uris, instead of treating every one as a plain file and reporting it missing.
- Files hands documents to Android through the FileProvider authority the app actually declares, with a write grant for apps that edit in place.
- Files opened from the desktop editor no longer stop at a thumbnail and a name: text of every extension is editable, and binary files open as a byte-preserving view that writes the same bytes back.

## [2.9.46] - 2026-11-24

### Fixed

- Home's icon grid stays fixed on the screen; dragging a finger on it no longer scrolls the desktop up and down.

## [2.9.45] - 2026-11-24

### Fixed

- UiPhotos now finds pictures already in the phone's storage. With photo access granted it shows a thumbnail grid from Android's media library, and the Browse button opens the system photo picker for files that are not indexed yet.
- With the taskbar set to the left, the app drawer now opens from the bottom-left corner as well instead of staying on the right.
- Fixed a crash when opening the music player: the navigation bar no longer casts its toggle to the wrong button type while inflating.

## [2.9.44] - 2026-11-24

### Fixed

- Bellatrix's home now shows the phone's own wallpaper instead of a stale saved copy. A still picture picked in Background becomes the system wallpaper, and a wallpaper changed from Android Settings appears in Bellatrix right away.
- Video wallpapers keep the Video type selected after they are applied. Video sound now comes from one player, so it is no longer doubled.
- Added a wallpaper volume slider for video wallpapers in Settings → Personalize → Background.

## [2.9.43] - 2026-11-24

### Added

- The existing Settings → Personalize → Background picker now accepts any file: images, animated images and video formats are detected from the file itself instead of a short MIME allowlist. The picked clip is also saved as a theme background, so Bellatrix's live wallpaper can keep showing it in other formats or when the launcher is not in front. Media3 exports still produce the trimmed video pair when supported; other containers fall back to the original file.
- Shell-level app install through Shizuku or Sui, exposed from the existing PC Update dialog. Root, ADB shell, USB debugging and Android 11+ wireless debugging all reach the same privileged service; the launcher asks for shell permission in the same Settings surface and shows the current access state there.

## [2.9.42] - 2026-11-24

### Added

- Coding agents in Linux can now modify Bellatrix's native views and UI logic from `~/.config/bellatrix/native-ui/`. `look.toml` matches real taskbar, start menu, action center, Settings, window and home views by resource id or class and changes their size, padding, background, border, text and icons in place.
- An embedded Lua runtime inside the existing `App.runtime` runs `ui.lua` from the same directory. Scripts can hook clicks, long-presses and gestures, edit native adapter data, pin taskbar apps, open the existing Bellatrix Settings page and change window decorations. No second Activity, launcher runtime, home, drawer, Settings window or replacement renderer was added.
- Both files are watched while the launcher runs: a save reaches the views already on screen within a second, and the shared `errors.txt` names anything ignored. The shipped files are neutral templates, with active taskbar and Settings examples in `examples/`.
- `README.md` beside those files documents every surface, selector, property and `nativeui` API call, and the guest `AGENTS.md` points agents to it.

## [2.9.41] - 2026-11-23

### Fixed

- A widget's `screen { }` now opens over Bellatrix's native home, above its windows, drawer and taskbar. Back closes that screen instead of leaving the launcher.
- Animated home widgets pause while the native start menu, an app window, the window scrim or an open widget screen covers home, and resume when home is clear again.

## [2.9.40] - 2026-11-23

### Fixed

- Linux terminal windows now use the same Keyboard suggestions setting as home terminals, so word and clipboard suggestions from the phone keyboard work there too.
- Restored the Keyboard suggestions switch in native Settings → Time & Language → Typing after the Compose Settings screens were removed.

## [2.9.39] - 2026-11-23

### Fixed

- Permissions on Android 13 (SDK 33): the native Settings page now registers permission dialogs with the fragment that owns them, so reopening the page no longer crashes with "Can not register for activity result after the activity has been resumed".
- Settings text now starts each sentence with a capital letter and stays in English in every translation. Licenses now uses the exact label "Open Source Software In Bellatrix".

### Removed

- The built-in Compose Settings port and its separate style, Linux, store and gesture screens. Existing shortcuts and widget links now open the matching Bellatrix-native Settings pages, with one runtime, one home and one settings window.

## [2.9.38] - 2026-11-23

### Fixed

- Restored the phone-folder picker helper used by the file manager and fixed the native Permissions fragment's saved-state imports; the Settings port compiles again.

## [2.9.37] - 2026-11-23

### Fixed

- Licenses, Packages and Permissions now open as Bellatrix-native Settings pages built from the launcher's own cards, instead of the ported Compose screens. Existing links to those pages land on the native ones.
- Licenses, package and permission strings name Bellatrix instead of Omalauncher in every translation.

## [2.9.36] - 2026-11-22

### Fixed

- File manager: initialized the copy/move worker executor, corrected inverted delete logic for multi-item copy, propagated folder-copy failures, and made the conflict dialog cancel path release the worker.
- Browser and apps: sanitized JS-download filenames, disabled file-origin cross-origin access, stopped clearing the shared main-handler callbacks, and fixed zoom, popup, clipboard, permission, download-receiver, playback and track-state handling.
- Native launcher: corrected taskbar context-menu targeting, Linux key-bar bridge ownership, editor shim recreation, leave animations, start-menu items, desktop rename indexing, keyboard delete handling, folder geometry and pulled-panel state.
- Settings and Linux: guarded the home-role check on Android 6–9, made package/GPU/CPU state observable while work runs, and keyed store result messages to the selected entry.
- Widgets and OWL: fixed native taskbar skin leaks/state/dp/padding, icon caching, animation specs and preview cleanup; added telephony permission and backoff, audio-capture restart cleanup, AirPods fallback and image retry; corrected `min`/`max`, empty-string `replace`, shader animation detection and the removed `appAction("share")` word.
- Theme, voice and wallpaper: guarded API 28 image decoding, validated theme colors, filtered guest images, made wallpaper teardown asynchronous, fixed Codex stop and Pi retry reporting, released Media3 transformers and corrected the mini wallpaper format.
- Browser widget timers now use a counted lifecycle so an old activity's stop callback cannot pause timers while a new home activity is visible.
- CI and manifest: fork pull requests no longer require signing secrets, pin shortcuts are exported to the system, the proot source hash is verified, stale share-only paths were removed, and the widget signal source has the phone-state permission it needs.

## [2.9.35] - 2026-11-22

### Fixed

- Launcher crash on Android 13 relaunch (e.g. RMX3491): home OWL tiles are now composed only after the native desktop has been measured. Tile geometry also treats an empty grid as 1 pixel instead of calling `coerceIn(1, 0)`.
- Added a JVM regression test for tile geometry with an unmeasured grid.

## [2.9.34] - 2026-11-22

### Added

- The launcher's own Settings window now exposes **system updates**, **fast system calls**, **stay alive in the background**, **packages**, **permissions** and **licenses**. The Linux, PC Update, Privacy and About pages carry cards that open the existing screens, which were implemented but had no entry point from the running launcher.

### Fixed

- Home widgets tick while home is visible: the native activity now calls `homeStarted()` / `homeStopped()`.
- Widget permission prompts follow the native activities through `WidgetAsks` on resume and pause.
- Browser WebView timers follow home visibility through `BrowserPages.started(...)`.

### Removed

- Launcher backup/restore logic and its Settings card. Platform backup rules are unchanged.
- Widget sharing: QR/link export and import, store publish, shared-widget agent commands, share strings, docs and the ZXing dependency. File sharing and the normal widget store remain.

## [2.9.33] - 2026-11-22

### Added

- The guest-side `bellatrix` command is installed again. Agents and scripts in Void Linux can query phone location, calendar, AirPods, battery, notifications, folders, and share/copy files through the launcher bridge.
- Full license texts ship with the app, so Settings → Licenses opens the real notices.
- The guest gets a phone-sized `fastfetch` config, themed fallbacks for foot, btop, Pi and Claude Code, and a small Bellatrix wordmark for the fastfetch logo.
- Tests cover the `bellatrix` command contract and the fastfetch config adaptation.

### Fixed

- Without **All files access**, the guest still sees the launcher-owned shared storage at `/sdcard`, so `bellatrix ls/get/put/pick` and `/sdcard` paths keep working under scoped storage.
- Terminal font family and size in `style.toml` now actually reach `foot`, including on first start.
- Icon packs use the shared appfilter parser: activity-specific icons win, activity aliases fall back to the app icon, and density-specific drawables are used. Work/profile rows pass their launcher activity to the pack.
- The eight translated locales have the missing widget/drawer/lock/voice strings again.

## [2.9.32] - 2026-11-22

### Fixed

- **Lock/Unlock** in the native widget menu now toggles in place immediately, both ways, without reopening the launcher. The tile's grip also disappears or returns on the same tap.
- The resize corner has no visible box or handle any more. Its bottom-right hit area is still there, but nothing is drawn on top of the widget.
- The Coding Agents panel header now shows only **Coding Agents**. The overlapping **Choose an agent** subtitle and settings gear are gone.
- `android.device` and the fetch widget are back to Omalauncher's exact behavior: `{model, maker, android, sdk, soc}` from `Build.*`, with no synthesized labels or extra fields.
- The launcher icon is generated from `/sdcard/Bellatrix.png`.

## [2.9.31] - 2026-11-22

### Added

- The taskbar's **Widget Zone** is now the **Coding Agents** picker. It lists installed agents with their logos, marks the current default, and choosing one makes it the default and opens it. Its taskbar icon is now a dedicated coding-agents icon.

### Changed

- Coding Agents no longer appear in the app drawer or the app-drawer filter. Install and remove them from the standalone Coding Agents settings page or from the picker's **Manage agents** button.

### Fixed

- Widget drag no longer blinks, trails, or feels heavy. Position is applied in Compose's placement phase without remeasuring the OWL tile, and movement uses Compose's own per-event delta so the tile follows the finger instead of lagging a frame behind.
- The bottom-right resize grip is now decisive: pressing it starts resizing immediately, its touch band matches the visible grip, and it is no longer mistaken for a body drag.
- The app drawer's old Recommended reservation is gone; the app grid now fills the available space between the title and footer instead of leaving 318 dp of dead space.
- Floating terminal pixels now render through a `TextureView`, so raising a terminal puts its content above ordinary Views. Coding Agents can no longer cover the terminal's text.

## [2.9.30] - 2026-11-22

### Added

- **Lock widget** in the native tile popup. A locked tile keeps its exact pixel rectangle, still opens on tap, but cannot be moved or resized; its resize grip is hidden. The same menu item becomes **Unlock widget**. The lock persists per widget across restarts.

### Changed

- Moving or resizing a widget now requires a deliberate hold first. A quick swipe is ignored instead of dragging the tile, so tapping a widget (or its controls) no longer turns into an accidental move. Hold the tile, then drag; or hold and release to open the popup menu.

### Fixed

- Widget drag/resize is now applied in one Compose layout pass instead of separate offset and size passes. That removes the one-frame size/position mismatch that showed up as judder or blinking while moving a tile.
- The native home overlay still avoids recomposing OWL content on every pointer event; only the tile's layout node is invalidated during a drag.

## [2.9.29] - 2026-11-22

### Added

- `android.device` now exposes `label`, `brand`, `device`, `product`, `board` and `hardware`. Missing Android identity fields are null, and `label` is the first real name the phone reports. The fetch widget uses it for its host line, so a generic `MODEL` no longer leaves the device blank.

### Changed

- Native home tiles now have exactly one resize grip, at the bottom-right corner. Drag it right or down to grow, left or up to shrink; the tile body still moves the widget. The edge/corner dot ring is gone.
- Drag geometry is held in the layout/offset phase instead of the widget's composition phase, so moving or resizing no longer rebuilds the OWL scene on every pointer event.
- Documentation now describes the `.owl` file workflow as Bellatrix's Linux-style ricing loop: edit a plain file, preview with `owl-check`, and drive live state with `owl-send`, while the native shell stays authoritative.

### Fixed

- Resize used the tile's screen origin against pointer coordinates that were already tile-local, so grips missed except near the top-left. The bottom-right grip now uses tile-local coordinates directly.
- Fastfetch-style device detection falls back from model to product, device, board, brand and finally `phone` instead of showing an empty host.

## [2.9.28] - 2026-11-22

### Added

- Holding a widget or face tile opens Bellatrix's own native context-menu `PopupWindow` with **Edit** and **Remove**. There is no always-visible dropdown button and no Compose imitation menu.

### Changed

- Drag moves a tile immediately; a hold-and-drag resizes from the edge or corner under the finger. Resize now uses tile-local coordinates, so every edge and corner works instead of only tiles near the screen origin. Tiles still move and resize freely by pixel, may overlap, and are clipped without a home border.
- Edit still routes to the default Coding Agent, or the standalone Coding Agents page when no agent is installed.

### Fixed

- Coding Agent startup flags are inserted after the agent binary instead of the first shell token. Opening Edit with OpenCode or Kilo no longer runs `cd --standalone ...` and drops into a bare shell.

## [2.9.27] - 2026-11-22

### Added

- Widget and face tiles now have a tile menu with **remove** and **edit**. Remove moves the `.owl` file to `.removed/`; edit starts a Coding Agent session for that file, or opens the standalone Coding Agents page if no agent is installed.
- A tile's starting rectangle is declared on its root `Box`/`Flex`/`Anchor` with `width`, `height`, `size`, `fill`, `offset` and `anchor`. Tiles can overlap, and drag/resize geometry is saved as free pixels rather than grid cells.

### Changed

- Long-press selects a tile; dragging it moves it anywhere, and dragging any edge or corner resizes it freely. The home area is clipped to its real bounds with no visible border line.
- The APK requests 90 Hz where the device offers it, makes hardware acceleration explicit, and lets OWL animations and Linux window compositing run up to 90 fps. OWL 3D scenes were already implemented and were left unchanged.

## [2.9.26] - 2026-11-22

### Added

- Native home widget tiles can be resized by hand: long-press a tile to select it, then drag its bottom-right handle in whole grid cells. The top-right button edits that tile's `.owl` file. The size is saved to `layout.toml` immediately.

### Fixed

- `taskbar.owl` now restyles the real native taskbar views instead of adding a second Compose taskbar on top. The root `Box` properties `background`, `radius`, `border`, `borderColor` and `padding`, a visible `Flex`/`Row`/`Column` `gap` for task-button spacing, and a visible `Text` color for icon tint change the native bar; a transparent file restores Bellatrix's shipped look. This removes the stray oval/press spot caused by the overlay.
- Widget tiles are clipped and clamped to the native home area above the taskbar, with a visible home border, so they cannot escape the home view after rotation or resize.
- The native Liquid Glass **Check for updates** dialog is now dark in both light and dark system modes.

## [2.9.25] - 2026-11-22

### Fixed

- Declarative `widget` and `face` files now appear as tiles on the native `MainActivity` home grid, at the real grid cells and size, instead of only being compiled into the unused Compose launcher.
- A tile's own `onTap` and a long-press to edit its `.owl` file work on those native tiles; taps elsewhere still reach Bellatrix's icons, windows and taskbar.
- The taskbar OWL overlay is explicitly transparent and non-focusable, so it no longer leaves a stray circle or press spot on the native taskbar.

## [2.9.24] - 2026-11-22

### Added

- `home.owl` now skins the real Bellatrix desktop area and `taskbar.owl` now skins the real native taskbar, at the size of those views. They are drawn over the existing launcher views, never as a second home screen or a separate runtime.
- Long-press empty home now offers **new widget file**, **edit home surface** and **edit taskbar surface** on the native home used by MainActivity, all opening Bellatrix's own editor.

### Changed

- The seeded `home.owl` and `taskbar.owl` use a full-size `Box`/`Anchor` with hidden `Flex` modules and `anchor` (owl 24). They start transparent so the shipped Bellatrix look stays; set a `background` or add nodes to cover or decorate the native surface.
- The unused Compose prompt bar no longer reserves fixed 40dp/28dp extra strips for OWL; `taskbar.owl` draws over the bar's own bounds instead.
- Agent prompts and bundled widget docs describe the native-surface behavior and the exact edit entries.

### Fixed

- OWL surface files are now drawn from a panel's compiled nodes (the `screen` tree) rather than the empty tile `root`, so editing them changes what is visibly drawn.
- `owl-check` previews `home.owl` at the desktop area's size and `taskbar.owl` at the taskbar's size, without a swipe panel's backdrop, so the PNG matches what OWL draws on the native surface.

## [2.9.23] - 2026-11-22

### Fixed

- Widget removal on the one home page now uses the original compiled spec, so removing a tile no longer leaves a ghost until the next reload.
- Face files and old owl files with a `page:` no longer sort by that stale page number; every file is normalized to page 1 before placement and instance startup.


## [2.9.22] - 2026-11-22

### Added

- Bellatrix home is now hard-coded to exactly one native page. Widgets, faces and pinned apps all land there; there is no empty feed page, no face page, no second tile page and no two-up page on a foldable.
- `home.owl`, `taskbar.owl`, a new `widget-*.owl` and a new `face-*.owl` now ship with working `Flex`, `Box`, `Anchor` and `anchor` examples, so the declarative layouts can be tested immediately without waiting for an agent or a separate edit step.
- When the one home page is full, a new tile takes the least crowded spot and is drawn on top, so a widget created by the user or an agent is still visible on home.

### Changed

- `page:` in any owl file is ignored; `order:` and `size:` still place a new tile, and `~/.config/bellatrix/home/layout.toml` owns its cell afterwards.
- `home.empty-page-left`, `home.empty-page-right` and `home.home-page` are deprecated and removed from the Style menu; old `style.toml` files are migrated to the single-page behavior.
- Face files are now ordinary tiles on the one home page instead of full-screen swipe pages. Widget docs, agent prompts and templates were updated to say so.


## [2.9.21] - 2026-11-21

### Added

- Bellatrix home and taskbar can now be riced in place with OWL. `home.owl` and `taskbar.owl` are declarative `panel` files rendered inside Bellatrix's own bar with `Flex`, `Box`, `Anchor` and the `anchor` property (owl 24), Waybar-style — not a second launcher screen.
- Long-press empty home now offers **new widget file**, **edit home bar** and **edit taskbar**. A widget tile's **edit file** action edits that widget, and empty-page invites create widget or face files directly. All open Bellatrix's native editor without Linux or a coding agent.
- Agent prompts and bundled widget docs now name the exact home/taskbar OWL files and the Flex/Box/Anchor workflow.

### Changed

- `home.owl` and `taskbar.owl` are excluded from gesture panels so they can't be swiped open as a separate screen.
- Bundled widget examples and docs use Bellatrix theme and state paths instead of the previous upstream names.


## [2.9.20] - 2026-11-21

### Fixed

- PC Update dialog no longer crashes on Android 12+ vendors whose `DecorView` is null before the first frame; background blur is applied after `show()` and guarded.
- Guest foot theme now uses the correct color section (`[colors-dark]` on foot 1.26+) and the correct `regularN`/`brightN` keys without a `#` prefix, so terminals start without `invalid section name: colors`.

### Changed

- Launcher update action is now **Download From Github**; the launcher no longer downloads or installs APKs itself.
- Release notes no longer include **Notes** or **Commits since** sections.
- Removed the **Recommended** section from the App Drawer.
- Removed the "Production-ready desktop-style launcher for Android." line from README.


## [2.9.19] - 2026-11-21

### Added

- OWL 24: `Flex` (Waybar-style wrapping flex row), `Anchor` and the `anchor` property for pinning children to an `Anchor`/`Box` edge.
- Bellatrix home and taskbar are agent-editable: taskbar pins live in `~/.config/bellatrix/taskbar/layout.toml`, with `errors.txt` for ignored edits; widgets use the existing `~/.config/bellatrix/widgets/` and home `layout.toml`.
- Coding Agents can create and edit Bellatrix themes in `~/.config/bellatrix/themes/`; local theme folders and backgrounds apply within a second.
- PC Update popup now uses native Bellatrix Liquid Glass (translucent fill, sheen, rim, and background blur on Android 12+).

### Changed

- Removed Omarchy theming completely: no upstream theme release, theme catalog, repo installer, Omarchy paths, shims, or UI strings. Themes are Bellatrix's own local files, using the shipped default palette.
- Terminal keyboard toggle icon and click logic removed; tapping the terminal or a Coding Agents chat box still raises the keyboard.


## [2.9.18] - 2026-11-21

### Added

- PC Update popup with the GitHub release version, changelog, and links to the release.
- Direct APK install from the launcher, plus an **Open in Chrome** fallback to the release page.
- `REQUEST_INSTALL_PACKAGES` permission and an update cache path for the launcher FileProvider.
- Changelog-driven GitHub Release notes: What's New, install instructions, SHA-256, commit list, and full changelog link.

### Changed

- Settings navigation order is now **System → Linux → Coding Agents → ...**.
- Coding-agent action label is now **Open** instead of `interactive`.
- PC Update shows the version from `BuildConfig.VERSION_NAME`, so it always matches the APK.
- Release workflow checks out full tag history and requires a matching changelog section before publishing.

### Fixed

- Taskbar Terminal closes when its already-open window is tapped again.
- Every window X now follows the real close path, restores focus to another visible window, and clears the start-menu overlay.
- Coding Agents navigation icon is 20dp like the other settings items.

## [2.9.17] - 2026-11-21

### Fixed

- True close for Settings, Explorer, Linux, agent, and other Bellatrix windows.
- Focus and taskbar state after closing or minimizing a floating window.
- Oversized Coding Agents settings navigation button.

## [2.9.16] - 2026-11-21

### Added

- Per-agent dropdown actions: Open, install, remove, and log.

### Fixed

- Removed the redundant install-all and default-agent settings cards.
- Floating-window focus and full close behavior for Linux and agent windows.

## [2.9.15] - 2026-11-21

### Changed

- Coding-agent launches are generic and proot-safe, with per-agent startup flags and taskbar tags.
- Terminal windows are reused from the taskbar instead of creating duplicates.

## [2.9.14] - 2026-11-21

### Fixed

- Restored one settings card per coding agent after the combined-card regression.

## [2.9.13] - 2026-11-21

### Changed

- Combined coding-agent install card experiment.

## [2.9.12] - 2026-11-21

### Added

- Native Bellatrix Settings page for Coding Agents.
- Bellatrix-only settings cards and dropdowns for agent management.
