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

-- Do not fight the user: a taskbar that already has pins is left alone.
if #nativeui:pins() == 0 then
    for _, key in ipairs(dock) do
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
