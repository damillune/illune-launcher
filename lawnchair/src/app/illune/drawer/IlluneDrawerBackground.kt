package app.illune.drawer

import android.content.Context
import androidx.core.graphics.ColorUtils
import app.lawnchair.util.getAllAppsBackgroundColor

/**
 * Illune: app drawer background.
 */
object IlluneDrawerBackground {

    /**
     * Drawer panel color when the window blur is unavailable (battery saver, device without
     * blur support...). Like the Pixel Launcher, the panel becomes fully opaque so that app
     * labels stay readable, while keeping the user's custom drawer color.
     */
    @JvmStatic
    fun blurFallbackColor(context: Context, defaultColor: Int): Int =
        ColorUtils.setAlphaComponent(getAllAppsBackgroundColor(context, defaultColor), 255)
}
