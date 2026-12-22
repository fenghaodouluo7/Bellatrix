# MiDesk

MiDesk is this fork's macOS-flavoured shell for Bellatrix. It keeps Bellatrix's
one home, taskbar, window layer and runtime; the MiDesk files change how those
native views look and where the launcher's own windows open.

## First pass

The three native-ui files and the taskbar OWL skin are shipped as the fork's
defaults, so a fresh install starts as MiDesk:

- **Dock** — `taskbar.owl` makes the outer taskbar bar almost transparent and
  sets a tighter icon gap. `look.toml` paints the centered Start-button-and-app
  row as a rounded translucent Dock pill, raises it above the bottom edge and
  hides the taskbar search pill. `ui.lua` pins the normal MiDesk apps when the
  taskbar has no pins yet and dims the Dock while it is touched.
  **Limitation:** the native 3.4.27 outer taskbar still spans the full width
  (transparent); the separate left quick button and right system tray sit
  outside the pill. A true window-level centered Dock needs a layout change in
  the fork.
- **Start menu** — `look.toml` styles the real Start Menu as a dark, rounded
  Spotlight-like panel with a lighter search field.
- **Windows** — `look.toml` gives native Bellatrix windows a dark glass title
  bar and colors the minimize/resize/close glyphs. It also carries a
  `UI*` rule for 82% × 80% floating windows with 16 dp gaps. On the installed
  3.4.27 build, windows opened on top of that rule still came out full-screen,
  so floating geometry is present but unverified/likely needs fork work.
- **Keyboard** — `keys.toml` binds Super+T (terminal), Super+Shift+F (files),
  Super+Shift+S (settings), Super+Shift+A (coding agents), Super+Shift+V
  (voice), Super+Shift+L (Linux settings) and Super+W (close the focused
  window).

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
`#B31C1C1E` / `#2EFFFFFF` are correct. Putting those AARRGGBB values in OWL
makes the skin nearly transparent.

## Linux setup notes (3.4.27, 2026-12)

- The stock Void repository was unusably slow here. A Void rootfs whose
  `/usr/share/xbps.d/00-repository-main.conf` points at
  `https://repo-fastly.voidlinux.org/current/aarch64` can be placed at
  `Android/data/com.bellatrixos/files/void-aarch64-ROOTFS-20250202.tar.xz`
  before starting setup; Bellatrix uses an existing file there and skips its
  download.
- After the packages step, setup may stop at `xkbcli: not found` while compiling
  the US keymap. On the installed 3.4.27 this was worked around by supplying a
  valid keymap at `files/keymap.xkb`; setup then finished. A fork should
  install `libxkbcommon-tools` or ship a keymap fallback instead.

## Not in this pass yet

- an always-on macOS menu bar above app windows (the current top-level
  launcher/Start menu is the menu surface);
- trackpad gestures, Dock magnification and auto-hide;
- a window adaptation layer for third-party Android apps;
- MiDesk app name/icons.
