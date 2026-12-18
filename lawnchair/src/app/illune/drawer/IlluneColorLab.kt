package app.illune.drawer

import android.content.Context
import android.content.SharedPreferences
import androidx.core.graphics.ColorUtils
import app.lawnchair.LawnchairLauncher
import app.lawnchair.theme.color.tokens.ColorToken
import app.lawnchair.theme.color.tokens.DayNightColorToken
import app.lawnchair.theme.color.tokens.Shade
import app.lawnchair.theme.color.tokens.StaticColorToken
import app.lawnchair.theme.color.tokens.Swatch
import app.lawnchair.theme.color.tokens.SwatchColorToken
import app.lawnchair.theme.color.tokens.setAlpha
import app.lawnchair.theme.color.tokens.setLStar

/**
 * Illune: "color lab" for the app drawer.
 *
 * Lets the user tune, separately for the light and dark themes, the two translucent layers of
 * the drawer card (a palette-colored layer drawn over a near-neutral base layer) and the
 * backdrop drawn behind the card, in order to match the Pixel Launcher.
 *
 * Defaults are the Pixel Launcher look, matched by eye on a Pixel by Illune (December 2026).
 * The public AOSP recipe (Android 16 QPR2 / 17) is lighter and more transparent:
 * - shade_panel_fg = accent1_100 (light) / accent1_800 (dark) at 32%
 * - shade_panel_bg = neutral1 at L* 98 (light) / L* 4 (dark) at 32%
 * - shade_panel_scrim = #404040 (gray, L* ~27) at 40%
 */
object IlluneColorLab {

    enum class Palette { GRAY, NEUTRAL1, NEUTRAL2, ACCENT1, ACCENT2, ACCENT3 }

    enum class Layer(val key: String) { COLOR("fg"), BASE("bg"), BACKDROP("scrim") }

    data class LayerSpec(val palette: Palette, val lightness: Int, val opacity: Float)

    private const val PREFS_NAME = "illune_prefs"
    private const val KEY_ENABLED = "color_lab_enabled"
    private const val KEY_PREFIX = "color_lab_"

    /** The Pixel Launcher recipe. */
    fun defaultSpec(layer: Layer, dark: Boolean): LayerSpec = when (layer) {
        Layer.COLOR -> if (dark) {
            LayerSpec(Palette.ACCENT1, 20, 0.32f)
        } else {
            LayerSpec(Palette.ACCENT1, 90, 0.44f)
        }
        Layer.BASE -> if (dark) {
            LayerSpec(Palette.NEUTRAL1, 4, 0.30f)
        } else {
            LayerSpec(Palette.NEUTRAL1, 97, 0.60f)
        }
        Layer.BACKDROP -> if (dark) {
            LayerSpec(Palette.NEUTRAL1, 0, 0.64f)
        } else {
            LayerSpec(Palette.NEUTRAL1, 5, 0.36f)
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(layer: Layer, dark: Boolean, field: String) =
        "$KEY_PREFIX${if (dark) "dark" else "light"}_${layer.key}_$field"

    /** On by default: the Pixel look is Illune Launcher's default drawer style. */
    @JvmStatic
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        applyChanges()
    }

    fun getSpec(context: Context, layer: Layer, dark: Boolean): LayerSpec {
        val sp = prefs(context)
        val default = defaultSpec(layer, dark)
        val palette = sp.getString(key(layer, dark, "palette"), null)
            ?.let { name -> Palette.entries.firstOrNull { it.name == name } }
            ?: default.palette
        val lightness = sp.getInt(key(layer, dark, "lightness"), default.lightness).coerceIn(0, 100)
        val opacity = sp.getFloat(key(layer, dark, "opacity"), default.opacity).coerceIn(0f, 1f)
        return LayerSpec(palette, lightness, opacity)
    }

    fun setPalette(context: Context, layer: Layer, dark: Boolean, palette: Palette) {
        prefs(context).edit().putString(key(layer, dark, "palette"), palette.name).apply()
        applyChanges()
    }

    fun setLightness(context: Context, layer: Layer, dark: Boolean, lightness: Int) {
        prefs(context).edit().putInt(key(layer, dark, "lightness"), lightness.coerceIn(0, 100)).apply()
        applyChanges()
    }

    fun setOpacity(context: Context, layer: Layer, dark: Boolean, opacity: Float) {
        prefs(context).edit().putFloat(key(layer, dark, "opacity"), opacity.coerceIn(0f, 1f)).apply()
        applyChanges()
    }

    /** Back to the Pixel recipe for every layer (the on/off switch is kept). */
    fun reset(context: Context) {
        val sp = prefs(context)
        val editor = sp.edit()
        sp.all.keys
            .filter { it.startsWith(KEY_PREFIX) && it != KEY_ENABLED }
            .forEach { editor.remove(it) }
        editor.apply()
        applyChanges()
    }

    /** Drawer card color: the color layer composited over the base layer. */
    @JvmStatic
    fun panelColor(context: Context): Int =
        ColorUtils.compositeColors(resolve(context, Layer.COLOR), resolve(context, Layer.BASE))

    /** Backdrop drawn behind the drawer card. */
    @JvmStatic
    fun backdropColor(context: Context): Int = resolve(context, Layer.BACKDROP)

    private fun resolve(context: Context, layer: Layer): Int = DayNightColorToken(
        token(getSpec(context, layer, dark = false)),
        token(getSpec(context, layer, dark = true)),
    ).resolveColor(context)

    private fun token(spec: LayerSpec): ColorToken {
        val base: ColorToken = when (spec.palette) {
            Palette.GRAY -> StaticColorToken(
                ColorUtils.LABToColor(spec.lightness.toDouble(), 0.0, 0.0).toLong() and 0xFFFFFFFFL,
            )
            Palette.NEUTRAL1 -> swatch(Swatch.Neutral1, spec)
            Palette.NEUTRAL2 -> swatch(Swatch.Neutral2, spec)
            Palette.ACCENT1 -> swatch(Swatch.Accent1, spec)
            Palette.ACCENT2 -> swatch(Swatch.Accent2, spec)
            Palette.ACCENT3 -> swatch(Swatch.Accent3, spec)
        }
        return base.setAlpha(spec.opacity)
    }

    private fun swatch(swatch: Swatch, spec: LayerSpec): ColorToken =
        SwatchColorToken(swatch, Shade.S500).setLStar(spec.lightness.toDouble())

    /** Recreate the launcher so the drawer picks up the new colors (like Lawnchair's opacity). */
    private fun applyChanges() {
        LawnchairLauncher.instance?.recreateIfNotScheduled()
    }
}
