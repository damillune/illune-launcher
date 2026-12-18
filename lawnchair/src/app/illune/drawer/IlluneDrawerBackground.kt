package app.illune.drawer

import android.content.Context
import androidx.core.graphics.ColorUtils
import app.lawnchair.util.getAllAppsBackgroundColor
import com.android.launcher3.Flags

/**
 * Illune: app drawer background.
 */
object IlluneDrawerBackground {

    /**
     * Color of the drawer card (bottom sheet):
     * - blur unavailable (battery saver...): opaque, like the Pixel Launcher;
     * - color lab enabled: the lab's two layers;
     * - otherwise: Lawnchair's custom color and opacity.
     */
    @JvmStatic
    fun panelColor(context: Context, defaultColor: Int, blurEnabled: Boolean): Int = when {
        Flags.allAppsBlur() && !blurEnabled -> blurFallbackColor(context, defaultColor)
        Flags.allAppsBlur() && IlluneColorLab.isEnabled(context) -> IlluneColorLab.panelColor(context)
        else -> getAllAppsBackgroundColor(context, defaultColor)
    }

    /** Backdrop behind the drawer card: from the color lab when enabled, else [defaultColor]. */
    @JvmStatic
    fun backdropColor(context: Context, defaultColor: Int): Int =
        if (IlluneColorLab.isEnabled(context)) IlluneColorLab.backdropColor(context) else defaultColor

    /**
     * Drawer panel color when the window blur is unavailable (battery saver, device without
     * blur support...). Like the Pixel Launcher, the panel becomes fully opaque so that app
     * labels stay readable, while keeping the user's custom drawer color.
     */
    @JvmStatic
    fun blurFallbackColor(context: Context, defaultColor: Int): Int =
        ColorUtils.setAlphaComponent(getAllAppsBackgroundColor(context, defaultColor), 255)
}
