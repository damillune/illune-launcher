package app.illune.qsb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.res.ResourcesCompat
import app.lawnchair.theme.color.tokens.ColorToken
import app.lawnchair.theme.color.tokens.DayNightColorToken
import app.lawnchair.theme.color.tokens.Shade
import app.lawnchair.theme.color.tokens.Swatch
import app.lawnchair.theme.color.tokens.SwatchColorToken
import app.lawnchair.theme.color.tokens.setLStar
import com.android.launcher3.R
import com.android.launcher3.util.Themes
import kotlin.math.roundToInt

/**
 * Illune: search bars (home and app drawer) like the Pixel Launcher.
 */
object IlluneSearchBar {

    enum class Bar { HOME, DRAWER }

    /** Which search bar is being drawn: the app drawer bar provides [Bar.DRAWER]. */
    val LocalBar = staticCompositionLocalOf { Bar.HOME }

    private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"

    // Deep link used by Chrome to open Lens in the Google app
    private const val GOOGLE_APP_LENS_URI = "googleapp://lens"

    /**
     * Google Lens inside the Google app. Pixels don't have the standalone Lens app
     * that Lawnchair looks for, so the Lens button was missing.
     */
    @JvmStatic
    fun googleAppLensIntent(context: Context): Intent? {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_APP_LENS_URI))
            .setPackage(GOOGLE_APP)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent.takeIf { context.packageManager.resolveActivity(it, 0) != null }
    }

    /** App drawer search bar: same color as the private space card (with its transparency). */
    fun drawerBackgroundColor(context: Context): Int = Themes.getAttrColor(context, R.attr.groupHighlight)

    /** Transparency of [color], as the 0-100 value the search bar style expects. */
    fun drawerBackgroundAlpha(color: Int): Int = (Color.alpha(color) * 100f / 255f).roundToInt()

    /**
     * Pixel-style themed icons: the G blended in a gradient, a flat mic and a flat Lens.
     * Returns null to keep Lawnchair's icon.
     */
    fun pixelIcon(context: Context, @DrawableRes resId: Int, themed: Boolean, bar: Bar): Drawable? {
        if (!themed) return null
        return when (resId) {
            R.drawable.ic_super_g_color -> IlluneGradientGDrawable(context)
            R.drawable.ic_mic_color -> flatIcon(context, R.drawable.ic_mic_flat, bar)
            R.drawable.ic_lens_color -> flatIcon(context, R.drawable.ic_lens, bar)
            else -> null
        }
    }

    private fun flatIcon(context: Context, @DrawableRes resId: Int, bar: Bar): Drawable? {
        val drawable = ResourcesCompat.getDrawable(context.resources, resId, context.theme)?.mutate()
            ?: return null
        drawable.setTint(flatIconColor(bar).resolveColor(context))
        return drawable
    }

    // Measured on Pixel screenshots (issue #6): darker in the drawer than on the home screen
    private fun flatIconColor(bar: Bar): ColorToken = when (bar) {
        Bar.HOME -> DayNightColorToken(accent1(29.0), accent1(90.0))
        Bar.DRAWER -> DayNightColorToken(accent1(18.0), accent1(91.0))
    }

    private fun accent1(lStar: Double): ColorToken =
        SwatchColorToken(Swatch.Accent1, Shade.S500).setLStar(lStar)
}
