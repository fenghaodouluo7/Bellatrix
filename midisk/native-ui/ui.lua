-- MiDesk native UI script.
--
-- Runs inside Bellatrix's one App.runtime. The Dock is the launcher's real
-- taskbar restyled by look.toml and taskbar.owl; this file only gives a fresh
-- install its usual pinned apps and adds a small touch response.
version = 1

local dock = {
    "UIExplorer",
    "UIBrowser",
    "UINotepad",
    "UITerminal",
    "UIPhotos",
    "UIMusic",
    "UISettings",
}

-- The stock launcher seeds its own three default pins before this script runs,
-- so an empty-list guard would skip the Dock. Pin only what is missing and
-- leave the user's own pins alone.
local pinned = {}
for _, key in ipairs(nativeui:pins()) do
    pinned[key] = true
end
for _, key in ipairs(dock) do
    if not pinned[key] then
        nativeui:taskbar("pin", key)
    end
end

-- Dim the Dock while a finger is on it. This observes the touch; it does not
-- consume it, so taps, long-presses and drags still reach Bellatrix.
nativeui:onGesture("id:taskBar", "taskbar", function(view, action, x, y)
    if action == "down" then
        view:alpha(0.94)
    elseif action == "up" or action == "cancel" then
        view:alpha(1.0)
    end
end)
