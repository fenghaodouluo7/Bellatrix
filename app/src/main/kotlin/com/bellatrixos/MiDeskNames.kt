package com.bellatrixos

import android.content.Context

/**
 * MiDesk: human names for the launcher's own window keys (UIExplorer, UISettings…).
 * The Dock tooltip and the recent-apps icons used to show the raw key ("UIExplorer")
 * or a half-stripped one ("Explorer"); these are the names the rest of the shell uses.
 */
object MiDeskNames {
    fun label(context: Context, key: String): String? {
        val id =
            when (key) {
                "UIExplorer" -> R.string.midesk_item_files
                "UISettings" -> R.string.midesk_item_settings
                "UITerminal" -> R.string.midesk_item_terminal
                "UINotepad" -> R.string.midesk_name_notepad
                "UIBrowser" -> R.string.midesk_name_browser
                "UIPhotos" -> R.string.midesk_name_photos
                "UIMusic" -> R.string.midesk_name_music
                "UIVideo" -> R.string.midesk_name_video
                "UIInstaller" -> R.string.midesk_name_installer
                "UIVoice" -> R.string.midesk_name_voice
                "UILinuxWindow" -> R.string.midesk_name_linux_window
                else -> 0
            }
        if (id != 0) return context.getString(id)
        if (key.startsWith("linux:")) return key.removePrefix("linux:")
        return null
    }
}
