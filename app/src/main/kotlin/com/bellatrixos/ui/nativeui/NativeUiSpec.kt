package com.bellatrixos.ui.nativeui

import com.bellatrixos.theme.Toml

/**
 * The guest-editable description of Bellatrix's own views. It is not a theme or
 * a second UI: every rule is applied to a real native View already on screen.
 * Kept free of Android types so the JVM tests can read it.
 */
object NativeUiSpec {
    const val FILE = "look.toml"
    const val ERRORS = "errors.txt"
    const val README = "README.md"
    const val GUEST_DIR = ".config/bellatrix/native-ui"

    /** Bump when a rule or property changes meaning. Old files still read; they get a warning, not a rewrite. */
    const val VERSION = 1

    data class Selector(
        val kind: Kind,
        val value: String,
    ) {
        enum class Kind { ID, CLASS, TEXT, ALL }

        fun matches(
            surface: String,
            idName: String?,
            className: String,
            text: String?,
        ): Boolean =
            when (kind) {
                Kind.ALL -> true
                Kind.ID -> idName?.let { wildcard(value, it) } == true
                Kind.CLASS -> {
                    val simple = className.substringAfterLast('.')
                    wildcard(value, className) ||
                        wildcard(value, simple) ||
                        simple.startsWith(value, ignoreCase = true) ||
                        simple.endsWith(value, ignoreCase = true) ||
                        className.endsWith(value, ignoreCase = true)
                }
                Kind.TEXT -> text?.let { wildcard(value, it) } == true
            }

        private fun wildcard(
            pattern: String,
            text: String,
        ): Boolean {
            if (pattern == "*") return true
            val regex =
                buildString {
                    append('^')
                    for (c in pattern) {
                        when (c) {
                            '*' -> append(".*")
                            else -> append(Regex.escape(c.toString()))
                        }
                    }
                    append('$')
                }
            return Regex(regex, RegexOption.IGNORE_CASE).matches(text)
        }
    }

    data class Rule(
        val surfaces: Set<String>,
        val selectors: List<Selector>,
        val properties: Map<String, Any>,
    ) {
        fun appliesTo(surface: String): Boolean = "all" in surfaces || surface in surfaces || surface == "all" && surfaces.isNotEmpty()

        fun matches(
            surface: String,
            idName: String?,
            className: String,
            text: String?,
        ) = appliesTo(surface) && selectors.any { it.matches(surface, idName, className, text) }
    }

    /**
     * Geometry for a Bellatrix window. [patterns] are matched against the
     * window's class (UIMusic, UIExplorer, …); gaps and sizes are in dp unless
     * a size says otherwise, so a rule reads the same on every density.
     */
    data class WindowRule(
        val patterns: List<String>,
        val gaps: Float? = null,
        val width: Dim? = null,
        val height: Dim? = null,
        val state: String? = null,
    ) {
        fun matches(name: String?): Boolean {
            if (name == null) return false
            return patterns.any { pattern ->
                val regex =
                    buildString {
                        append('^')
                        for (c in pattern) {
                            if (c == '*') append(".*") else append(Regex.escape(c.toString()))
                        }
                        append('$')
                    }
                Regex(regex, RegexOption.IGNORE_CASE).matches(name)
            }
        }
    }

    data class Spec(
        val palette: Map<String, String> = emptyMap(),
        val rules: List<Rule> = emptyList(),
        val windowRules: List<WindowRule> = emptyList(),
    ) {
        companion object {
            val EMPTY = Spec()
        }
    }

    data class Parsed(
        val spec: Spec,
        val problems: List<String> = emptyList(),
    )

    /** An extracted size. Bare numbers are dp; text size defaults to sp in the applier. */
    data class Dim(
        val value: Float,
        val kind: Kind = Kind.DP,
    ) {
        enum class Kind { DP, SP, PX, PERCENT, MATCH, WRAP }

        companion object {
            fun of(value: Any?): Dim? {
                if (value is Number) return Dim(value.toFloat())
                val text = (value as? String)?.trim()?.lowercase() ?: return null
                return when {
                    text == "match" || text == "match-parent" || text == "fill" -> Dim(0f, Kind.MATCH)
                    text == "wrap" || text == "wrap-content" || text == "auto" -> Dim(0f, Kind.WRAP)
                    text.endsWith('%') -> text.dropLast(1).toFloatOrNull()?.let { Dim(it, Kind.PERCENT) }
                    text.endsWith("dp") -> text.dropLast(2).trim().toFloatOrNull()?.let { Dim(it) }
                    text.endsWith("sp") -> text.dropLast(2).trim().toFloatOrNull()?.let { Dim(it, Kind.SP) }
                    text.endsWith("px") -> text.dropLast(2).trim().toFloatOrNull()?.let { Dim(it, Kind.PX) }
                    else -> text.toFloatOrNull()?.let { Dim(it) }
                }
            }
        }
    }

    private val META_KEYS = setOf("surface", "match", "description")

    private val COLOR_KEYS =
        setOf(
            "background",
            "border",
            "text-color",
            "hint-color",
            "icon-color",
            "icon-tint",
        )

    private val DIM_KEYS =
        setOf(
            "width",
            "height",
            "min-width",
            "min-height",
            "padding",
            "margin",
            "radius",
            "border-width",
            "text-size",
            "icon-size",
            "elevation",
            "translation-x",
            "translation-y",
        )

    private val OTHER_KEYS =
        setOf(
            "alpha",
            "rotation",
            "scale-x",
            "scale-y",
            "visibility",
            "text-style",
            "text-align",
            "clip",
            "clickable",
            "focusable",
            "layout-gravity",
            "weight",
        )

    val PROPERTY_KEYS = COLOR_KEYS + DIM_KEYS + OTHER_KEYS

    fun defaults(): String =
        """
        # MiDesk native UI overrides.
        #
        # This preset reads the launcher's real taskbar, Start Menu and window title
        # bars in place: there is no second home, dock or renderer. taskbar.owl makes
        # the outer bar nearly transparent; this file paints the visible Dock pill.
        version = 1

        [palette]
        panel = "#B3F2F2F7"
        panel-strong = "#F2FFFFFF"
        border = "#33000000"
        text = "#1D1D1F"
        muted = "#806E6E73"
        accent = "#FF0A84FF"
        red = "#FFFF453A"
        yellow = "#FFFFD60A"
        green = "#FF30D158"

        # --- Dock ---------------------------------------------------------------

        # The outer bar stays full-width but its skin is nearly transparent. The
        # centered Start-button-and-app-list row gets the visible rounded glass pill.
        # The bar's outer size and the hidden search keep the Dock compact.
        [[rule]]
        surface = ["taskbar"]
        match = ["id:taskBar"]
        description = "MiDesk Dock: hug the pinned apps and float above the bottom edge"
        width = "wrap"
        height = 64
        margin = [0, 0, 0, 10]

        [[rule]]
        surface = ["taskbar"]
        match = ["id:taskBarList"]
        description = "MiDesk Dock: a rounded glass pill around Start and the pinned apps"
        background = "panel"
        border = "border"
        border-width = 1
        radius = 22
        padding = [8, 4]
        # Icons magnify past the pill (macOS Dock); the skin must not clip them to it.
        clip = false

        [[rule]]
        surface = ["taskbar"]
        match = ["id:taskbar_search_box", "id:taskbar_search_icon_n_label", "id:taskbar_search_icon"]
        description = "The Start Menu has Spotlight-style search; keep the Dock visually clean"
        visibility = "gone"

        [[rule]]
        surface = ["taskbar"]
        match = ["id:taskbar_actions"]
        description = "MiDesk: no Windows-style tray; the menu bar carries the status"
        visibility = "gone"

        # --- Start menu ----------------------------------------------------------

        [[rule]]
        surface = ["start-menu"]
        match = ["id:startMenuBg"]
        description = "MiDesk Spotlight-like Start Menu panel"
        background = "panel-strong"
        border = "border"
        border-width = 1
        radius = 20

        [[rule]]
        surface = ["start-menu"]
        match = ["id:startMenuSearch"]
        description = "Search field inside the MiDesk Spotlight panel"
        background = "#E8E8ED"
        radius = 14
        padding = [12, 8, 12, 8]
        text-color = "text"
        hint-color = "muted"

        # --- Window chrome -------------------------------------------------------

        [[rule]]
        surface = ["window"]
        match = ["id:title_bar"]
        description = "Glass title bar for every native Bellatrix window"
        background = "panel-strong"
        height = 40

        [[rule]]
        surface = ["window"]
        match = ["id:title"]
        text-color = "text"

        [[rule]]
        surface = ["window"]
        match = ["id:btn_minimize"]
        description = "MiDesk: yellow minimize dot, second from the left; the 26 dp button frame is the touch target and only the 18 dp dot inside shows"
        icon-color = "yellow"

        [[rule]]
        surface = ["window"]
        match = ["id:btn_resize"]
        description = "MiDesk: green zoom dot, third from the left; the button keeps its finger-sized frame"
        icon-color = "green"

        [[rule]]
        surface = ["window"]
        match = ["id:btn_close"]
        description = "MiDesk: red close dot, leftmost; the button keeps its finger-sized frame"
        icon-color = "red"

        # --- Rounded window corners ----------------------------------------------
        # The stock window backgrounds carry their own radius but never clip what is
        # drawn on top; NativeUiLook rebuilds the background from these rules and turns
        # on the outline clip, so the title bar and content follow the corner too.

        [[rule]]
        surface = ["window"]
        match = ["id:main_view_explorer"]
        description = "MiDesk: round the file manager's corners and clip its content"
        background = "#E8E8E8"
        radius = 16

        [[rule]]
        surface = ["window"]
        match = ["id:main_view_settings"]
        description = "MiDesk: round the Settings window's corners and clip its content"
        background = "#F3F3F3"
        radius = 16

        [[rule]]
        surface = ["window"]
        match = ["id:main_view"]
        description = "MiDesk: round the installer window's corners and clip its content"
        background = "#F3F3F3"
        border = "#D6D6D6"
        border-width = 1
        radius = 16

        [[rule]]
        surface = ["window"]
        match = ["id:main_view_br"]
        description = "MiDesk: round the browser window's corners and clip its content"
        background = "#E8E8E8"
        radius = 16

        [[rule]]
        surface = ["window"]
        match = ["id:main_view_img"]
        description = "MiDesk: round the viewer and music windows' corners and clip their content"
        background = "#F3F3F3"
        radius = 16

        # --- Window geometry -----------------------------------------------------

        [[window-rule]]
        match = ["UI*"]
        description = "MiDesk opens native windows floating with room to breathe"
        gaps = 16
        width = "82%"
        height = "80%"
        state = "floating"
        """.trimIndent() + "\n"

    fun parse(text: String): Parsed {
        if (text.isBlank()) return Parsed(Spec.EMPTY)
        val table =
            try {
                Toml.parse(text)
            } catch (e: Toml.Error) {
                return Parsed(Spec.EMPTY, listOf("look.toml ${e.message}; no native override was applied"))
            }
        val problems = mutableListOf<String>()
        val version =
            (table["version"] as? Number)?.toInt()
                ?: (table["version.level"] as? Number)?.toInt()
                ?: VERSION
        if (version != VERSION) problems += "version $version is not supported; rules were read as version $VERSION"

        val palette = linkedMapOf<String, String>()
        fun putPalette(
            name: String,
            value: Any?,
        ) {
            val color = value as? String
            if (color == null || hex(color) == null) {
                problems += "palette.$name takes a #rgb, #rrggbb or #aarrggbb color"
            } else {
                palette[name.lowercase()] = color
            }
        }
        @Suppress("UNCHECKED_CAST")
        val paletteTable = table["palette"] as? Map<*, *>
        if (paletteTable != null) {
            for ((key, value) in paletteTable) {
                val name = key as? String ?: continue
                putPalette(name, value)
            }
        } else {
            // The TOML reader flattens a [palette] section's keys to "palette.<name>",
            // so a nested table is only there for an inline `palette = { ... }`.
            var found = false
            for ((key, value) in table) {
                if (!key.startsWith("palette.")) continue
                found = true
                putPalette(key.removePrefix("palette."), value)
            }
            if (!found && "palette" in table) problems += "palette must be a table"
        }

        val rawRules: List<*> =
            when (val value = table["rule"]) {
                null -> emptyList<Any?>()
                is List<*> -> value
                else -> {
                    problems += "rule must be a list of [[rule]] tables"
                    emptyList<Any?>()
                }
            }

        val rules = mutableListOf<Rule>()
        rawRules.forEachIndexed { index, item ->
            if (item !is Map<*, *>) {
                problems += "rule $index is not a table"
                return@forEachIndexed
            }
            val surfaces = strings(item["surface"], "rule $index surface", problems).ifEmpty { listOf("all") }.toSet()
            val selectors =
                strings(item["match"], "rule $index match", problems)
                    .ifEmpty { listOf("all") }
                    .mapNotNull { selector(it, index, problems) }
            val properties = linkedMapOf<String, Any>()
            for ((key, value) in item) {
                val name = key as? String ?: continue
                if (name in META_KEYS) continue
                if (name !in PROPERTY_KEYS) {
                    problems += "rule $index: $name is not a native property"
                    continue
                }
                if (name in COLOR_KEYS && color(value, palette) == null) {
                    problems += "rule $index: $name takes a palette name or a hex color"
                    continue
                }
                if (name in DIM_KEYS && name != "padding" && name != "margin" && Dim.of(value) == null) {
                    problems += "rule $index: $name takes a size such as 8, 8dp or 50%"
                    continue
                }
                if ((name == "padding" || name == "margin") && !dims(value).all { it != null }) {
                    problems += "rule $index: $name takes one, two or four sizes"
                    continue
                }
                properties[name] = value ?: continue
            }
            rules += Rule(surfaces, selectors, properties)
        }
        val rawWindows: List<*> =
            when (val value = table["window-rule"]) {
                null -> emptyList<Any?>()
                is List<*> -> value
                else -> {
                    problems += "window-rule must be a list of [[window-rule]] tables"
                    emptyList<Any?>()
                }
            }

        val windowRules = mutableListOf<WindowRule>()
        rawWindows.forEachIndexed { index, item ->
            if (item !is Map<*, *>) {
                problems += "window-rule $index is not a table"
                return@forEachIndexed
            }
            val patterns = strings(item["match"], "window-rule $index match", problems)
            if (patterns.isEmpty()) {
                problems += "window-rule $index needs a match such as UIMusic or UI*"
                return@forEachIndexed
            }
            val rawGaps = item["gaps"]
            val gaps =
                when {
                    rawGaps == null -> null
                    rawGaps is Number -> rawGaps.toFloat()
                    rawGaps is String -> Dim.of(rawGaps)?.takeIf { it.kind == Dim.Kind.DP }?.value
                    else -> null
                }
            if (rawGaps != null && gaps == null) problems += "window-rule $index: gaps takes a number in dp"
            val width = item["width"]?.let { Dim.of(it) }
            val height = item["height"]?.let { Dim.of(it) }
            if (item["width"] != null && width == null) problems += "window-rule $index: width takes a size such as 70%"
            if (item["height"] != null && height == null) problems += "window-rule $index: height takes a size such as 80%"
            val state = item["state"] as? String
            if (state != null && state !in setOf("floating", "maximized", "fullscreen")) {
                problems += "window-rule $index: state takes floating, maximized or fullscreen"
            }
            windowRules += WindowRule(patterns, gaps, width, height, state)
        }
        return Parsed(Spec(palette, rules, windowRules), problems)
    }

    /** Parses one selector token from a script or a file; bad tokens are reported by [parse]. */
    fun selector(token: String): Selector? = selector(token, -1, mutableListOf())

    private fun selector(
        token: String,
        index: Int,
        problems: MutableList<String>,
    ): Selector? {
        val value = token.trim()
        return when {
            value == "all" || value == "*" -> Selector(Selector.Kind.ALL, "*")
            value.startsWith("id:", true) -> Selector(Selector.Kind.ID, value.substring(3).trim())
            value.startsWith("class:", true) -> Selector(Selector.Kind.CLASS, value.substring(6).trim())
            value.startsWith("text:", true) -> Selector(Selector.Kind.TEXT, value.substring(5).trim())
            else -> {
                problems += "rule $index: match \"$token\" must start with id:, class: or text:"
                null
            }
        }
    }

    private fun strings(
        value: Any?,
        what: String,
        problems: MutableList<String>,
    ): List<String> =
        when (value) {
            is String -> listOf(value)
            is List<*> -> value.mapNotNull { it as? String }
            null -> emptyList()
            else -> {
                problems += "$what takes text or an array of text"
                emptyList()
            }
        }

    /** One value for all sides, two for vertical/horizontal, four for left/top/right/bottom. */
    fun dims(value: Any?): List<Dim?> =
        when (value) {
            is String -> value.trim().split(Regex("\\s+")).map { Dim.of(it) }
            is Iterable<*> -> value.map { Dim.of(it) }
            is Array<*> -> value.map { Dim.of(it) }
            else -> listOf(Dim.of(value))
        }

    /** Resolves a palette name or hex string to an ARGB long. */
    fun color(
        value: Any?,
        palette: Map<String, String>,
    ): Long? {
        val raw = (value as? String)?.trim()?.lowercase() ?: return null
        return hex(palette[raw] ?: raw)
    }

    private fun hex(value: String): Long? {
        val raw = value.trim().lowercase()
        if (raw == "none" || raw == "transparent") return 0L
        val text = raw.trimStart('#').lowercase()
        if (text.any { it !in '0'..'9' && it !in 'a'..'f' }) return null
        return when (text.length) {
            3 -> {
                val r = "${text[0]}${text[0]}".toInt(16)
                val g = "${text[1]}${text[1]}".toInt(16)
                val b = "${text[2]}${text[2]}".toInt(16)
                0xff000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
            }
            6 -> "ff$text".toLong(16)
            8 -> text.toLong(16)
            else -> null
        }
    }
}
