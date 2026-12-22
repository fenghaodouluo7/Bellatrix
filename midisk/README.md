# MiDesk

MiDesk is this fork's macOS-flavoured shell for Bellatrix. It keeps Bellatrix's
one home, taskbar, window layer and runtime; the MiDesk files change how those
native views look and where the launcher's own windows open.

## v0.2 (current, verified on device 2026-12-22)

The three native-ui files, the taskbar OWL skin and the fork's Kotlin defaults
ship together, so a fresh install starts as MiDesk. The APK installs
side-by-side with stock Bellatrix as `com.bellatrixos.midesk` (app name
**MiDesk**); its dynamic-receiver permission and browser suggestion authority
are renamed so both apps can be installed at once.

- **Theme** — `midesk-light` is the built-in default (`ThemeStore`), a
  macOS-like light palette, and the legacy XML color scheme defaults to day
  mode, so the file manager and other old windows render light instead of
  dark. Tokyo Night stays available as a dark choice.
- **Dock** — `taskbar.owl` makes the outer taskbar almost transparent;
  `look.toml` paints the centered Start-button-and-app row as a rounded light
  glass pill (`panel = "#B3F2F2F7"`), raises it above the bottom edge and
  hides the taskbar search pill. `ui.lua` pins the normal MiDesk apps —
  adding only the ones missing, since the stock launcher seeds its own three
  defaults first — and dims the Dock while it is touched. Pins made from Lua
  now refresh the visible taskbar immediately (`TaskBarStore.changed` hands
  the list to the adapter) instead of waiting for a restart.
  **Limitation:** the native outer taskbar still spans the full width
  (transparent) and the separate left quick button sits outside it; the
  Windows-style right tray is hidden entirely (`taskbar_actions`), with its
  actions moved to the menu bar's status items.
- **Start menu** — `look.toml` styles the real Start Menu as a light, rounded
  Spotlight-like panel with a grey search field.
- **Windows** — `look.toml` gives native windows a light glass title bar and
  paints the three controls as round dots at the top-left in macOS order:
  red close, yellow minimize, green zoom (18 dp circles; every title bar —
  explorer, settings, image, webapp and the browser frame — leads with them).
  Its `UI*` rule opens windows **floating at 82% × 80% with 16 dp
  gaps** (slightly above center); this is verified working — the fork's
  `UIExplorer` now applies window rules even when the window was restored
  maximized, which is what made the stock build ignore the rule. Window
  corners are rounded to 16 dp in every orientation (`app_window_radius`;
  landscape used to be 0 dp). The shipped `look.toml` carries a corner rule
  per window container (file manager, settings, installer, browser,
  viewer/music): `NativeUiLook` rebuilds that background and turns on the
  outline clip — the path verified on device to render truly round corners,
  where the constructor's `clipToOutline` alone left them square.
- **Top menu bar** — `MiDeskTopBar` overlays a thin bar above the window
  layer: MiDesk and menu labels on the left, Wi-Fi, battery and a live clock
  on the right, and the Android status bar is hidden underneath it (a swipe
  down from the top edge still brings the system shade). Every label opens a
  light rounded dropdown beneath the bar: items wired to a launcher action
  (settings, Linux settings, coding agents, terminal, files, close window)
  run it through `GlobalKeys.handler`; cut/copy/paste, full screen, show
  desktop, minimize and zoom are shown disabled, as an unavailable macOS item
  would be. All labels come from `strings_midesk.xml` in six locales. The
  Wi-Fi and battery items open the action center and the clock opens the
  calendar, since the bottom-right tray is hidden.
- **Keyboard** — `keys.toml` binds Super+T (terminal), Super+Shift+F (files),
  Super+Shift+S (settings), Super+Shift+A (coding agents), Super+Shift+V
  (voice), Super+Shift+L (Linux settings) and Super+W (close the focused
  window).
- **Third-party apps** — MiDesk opens them in a system freeform window by
  launching as the shell through Shizuku (`am start --windowingMode 5`): MIUI
  honours a shell's freeform request where it ignores an app's own, and a
  shell start raises no "open another app" confirmation. Without a granted
  Shizuku permission the first tap asks for it (Shizuku's own dialog) and the
  app still opens in-process; grant it once and every later launch is a
  floating window.
- **Apple menu** — the MiDesk label opens the macOS Apple-menu shape: About
  This Mac (device dialog), Settings, Location, App Store, Recent Items (the
  last third-party apps opened), Force Quit (closes the focused window), Sleep,
  Restart…, Shut Down… (confirmed, run as the shell), Lock Screen and Log Out,
  with left glyphs and right shortcut hints.
- **Control Centre** — the status cluster at the right opens a glass panel
  with Wi-Fi / Bluetooth / Focus toggles, a media transport card, Screenshot /
  Lock / Display buttons and brightness and volume sliders.
- **Dock magnification** — dragging or hovering swells the icons under the
  pointer with the app's name in a bubble, and open apps carry round running
  dots; the icons are 36 dp in landscape.

### Fork fixes this needed

- `NativeUiSpec.parse` now reads the flattened `palette.<name>` keys the TOML
  reader produces for a `[palette]` section (upstream only looked for a nested
  table, so every palette name failed and those rule properties were dropped).
- `UIExplorer` applies `look.toml` window rules on every open, not only when
  the window is already floating.
- `TaskBarStore.changed` notifies the taskbar adapter, so a script pin shows
  up without a restart.

## Apply to an existing install without rebuilding

If Bellatrix's Linux environment is installed, copy this `midisk` folder into
the guest (for example to `~/midisk`), then run:

```sh
sh ~/midisk/install.sh
```

The launcher watches the files and applies them within a second. The files are
also the default templates in `NativeUiSpec`, `NativeScript`, `NativeKeysSpec`
and `OwlBars`, so a CI-built fork APK starts with MiDesk on a fresh install.

OWL colors use CSS order (`#rrggbbaa`), unlike native-ui `look.toml` colors
(`#aarrggbb`). `taskbar.owl` uses `#1C1C1E01` for the almost-transparent outer
bar; the visible Dock pill's `panel`/`border` colors are in `look.toml`, where
`#B3F2F2F7` / `#33000000` are correct. Putting those AARRGGBB values in OWL
makes the skin nearly transparent.

## Linux setup notes (3.4.27, 2026-12)

- The stock Void repository was unusably slow here. A Void rootfs whose
  `/usr/share/xbps.d/00-repository-main.conf` points at
  `https://repo-fastly.voidlinux.org/current/aarch64` can be placed at
  `Android/data/com.bellatrixos/files/void-aarch64-ROOTFS-20250202.tar.xz`
  before starting setup; Bellatrix uses an existing file there and skips its
  download. (Path is the stock package's; a side-by-side install uses
  `com.bellatrixos.midesk` instead of `com.bellatrixos`.)
- After the packages step, setup may stop at `xkbcli: not found` while compiling
  the US keymap. On the installed 3.4.27 this was worked around by supplying a
  valid keymap at `files/keymap.xkb`; setup then finished. A fork should
  install `libxkbcommon-tools` or ship a keymap fallback instead.

## Not in this pass yet

- trackpad gestures, Dock magnification and auto-hide;
- a window adaptation layer for third-party Android apps;
- MiDesk launcher icon (the app name is already MiDesk).
