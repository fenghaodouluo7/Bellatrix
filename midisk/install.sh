#!/bin/sh
# Run inside Bellatrix's Linux guest after copying the MiDesk folder there:
#   sh /path/to/midisk/install.sh
# Copies the preset over the guest-visible native-ui and taskbar.owl files.
set -eu

here=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
native="$HOME/.config/bellatrix/native-ui"
widgets="$HOME/.config/bellatrix/widgets"

mkdir -p "$native" "$widgets"
cp "$here/native-ui/look.toml" "$native/look.toml"
cp "$here/native-ui/ui.lua" "$native/ui.lua"
cp "$here/native-ui/keys.toml" "$native/keys.toml"
cp "$here/owl/taskbar.owl" "$widgets/taskbar.owl"

echo "MiDesk applied."
echo "look.toml, ui.lua and keys.toml -> $native"
echo "taskbar.owl -> $widgets"
echo "If the launcher is running, the new look is picked up within a second."
