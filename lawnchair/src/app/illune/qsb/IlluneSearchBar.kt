package app.illune.qsb

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.net.Uri
import android.os.Process
import android.speech.RecognizerIntent
import android.util.Log
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

    private const val TAG = "IlluneSearchBar"

    private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"

    // Google's voice search screen ("Listening..."); the generic voice command only flashes
    private const val ACTION_GOOGLE_VOICE_SEARCH =
        "com.google.android.googlequicksearchbox.action.CLASSIC_GSA_VOICE_SEARCH"

    // Sizes and spacing measured on Pixel screenshots (issue #6, build 8 feedback)
    private const val END_ICON_SCALE = 0.875f
    private const val END_ICON_WIDTH_DP = 56

    // The mic button overlaps the Lens button a little: their icons are 48dp apart, like the Pixel
    private const val END_ICON_OVERLAP_DP = 8
    private const val TEXT_MARGIN_START_DP = 44
    private const val TEXT_MARGIN_END_DP = 28
    private const val FOCUSED_EXTRA_END_SHIFT_DP = 4

    // Deep link used by Chrome to open Lens in the Google app
    private const val GOOGLE_APP_LENS_URI = "googleapp://lens"

    // Lens entry point of the home screen search bar (used by crDroid's launcher since 2025)
    private const val GOOGLE_APP_LENS_ACTIVITY = "com.google.android.apps.search.lens.LensExportedActivity"
    private const val GOOGLE_LENS_URI = "google://lens"
    private const val EXTRA_LENS_HOMESCREEN_SHORTCUT = "LensHomescreenShortcut"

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

    /** Mic button: Google's voice search screen, like the Pixel; otherwise the provider's own. */
    fun launchMic(context: Context, voiceIntent: Intent?) {
        if (voiceIntent?.`package` == GOOGLE_APP) {
            val googleVoiceSearch = listOf(
                Intent(ACTION_GOOGLE_VOICE_SEARCH),
                Intent(RecognizerIntent.ACTION_WEB_SEARCH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH),
            ).map {
                it.setPackage(GOOGLE_APP)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            if (googleVoiceSearch.any { start(context, it) }) return
        }
        voiceIntent?.let { start(context, it) }
    }

    /**
     * Lens button: the Google app's own Lens shortcut first, then the search bar entry point
     * of the Google app, then the older ways.
     */
    fun launchLens(context: Context, lensIntent: Intent?) {
        if (startGoogleLensShortcut(context)) return
        val homescreenLens = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_LENS_URI))
            .setComponent(ComponentName(GOOGLE_APP, GOOGLE_APP_LENS_ACTIVITY))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra(EXTRA_LENS_HOMESCREEN_SHORTCUT, true)
        if (start(context, homescreenLens)) return
        lensIntent?.let { start(context, it) }
    }

    private fun startGoogleLensShortcut(context: Context): Boolean = try {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val shortcut = if (launcherApps != null && launcherApps.hasShortcutHostPermission()) {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(GOOGLE_APP)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            launcherApps.getShortcuts(query, Process.myUserHandle())
                ?.filter {
                    it.isEnabled && (
                        it.id.contains("lens", ignoreCase = true) ||
                            it.shortLabel?.toString()?.contains("lens", ignoreCase = true) == true
                        )
                }
                // A shortcut simply named "Lens" first
                ?.minByOrNull { if (it.shortLabel?.toString()?.trim().equals("Lens", ignoreCase = true)) 0 else 1 }
        } else {
            null
        }
        if (shortcut == null) {
            false
        } else {
            launcherApps!!.startShortcut(shortcut, null, null)
            true
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Can't open the Lens shortcut of the Google app", t)
        false
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        if (context.packageManager.resolveActivity(intent, 0) == null) {
            false
        } else {
            context.startActivity(intent)
            true
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Can't open $intent", t)
        false
    }

    /**
     * Buttons at the end of a search bar: the last one (Lens or clear) touches the end of the bar,
     * so its pressed bubble follows the rounded end; the others move a bit towards it.
     */
    fun endIconModifier(isLast: Boolean): Modifier =
        if (isLast) Modifier else Modifier.offset(x = END_ICON_OVERLAP_DP.dp)

    /** Size of the G: a bit bigger on the home screen than in the app drawer, like the Pixel. */
    @Composable
    fun startIconSize(): Dp = when (LocalBar.current) {
        Bar.HOME -> 25.5.dp
        Bar.DRAWER -> 22.dp
    }

    /**
     * App drawer bar: the text field lies over the icons, so it must stop before the visible
     * ones (mic and Lens, or the clear button), or they can't be tapped. The text also starts
     * further from the G, like the Pixel.
     */
    fun fitTextField(views: List<TextView>, visibleEndIcons: Int) {
        val firstView = views.firstOrNull() ?: return
        val density = firstView.resources.displayMetrics.density
        val wrapperPaddingEnd = (firstView.parent as? ViewGroup)?.paddingEnd ?: 0
        val iconsDp = if (visibleEndIcons <= 0) {
            0
        } else {
            END_ICON_WIDTH_DP * visibleEndIcons - END_ICON_OVERLAP_DP * (visibleEndIcons - 1)
        }
        val marginEnd = maxOf(
            (TEXT_MARGIN_END_DP * density).roundToInt(),
            (iconsDp * density).roundToInt() - wrapperPaddingEnd,
        )
        val marginStart = (TEXT_MARGIN_START_DP * density).roundToInt()
        views.forEach { view ->
            val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return@forEach
            if (params.marginEnd != marginEnd || params.marginStart != marginStart) {
                params.marginEnd = marginEnd
                params.marginStart = marginStart
                view.layoutParams = params
            }
        }
    }

    /** App drawer bar while searching: the icons move a bit further to the side, like the Pixel. */
    fun focusedPaddingEnd(context: Context, initialPaddingEnd: Int): Int {
        val extra = (FOCUSED_EXTRA_END_SHIFT_DP * context.resources.displayMetrics.density).roundToInt()
        return maxOf(0, initialPaddingEnd / 2 - extra)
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
        return ScaledIcon(drawable, END_ICON_SCALE)
    }

    /** Draws an icon smaller, in the middle of its bounds. */
    private class ScaledIcon(
        icon: Drawable,
        private val scale: Float,
    ) : DrawableWrapper(icon) {
        override fun onBoundsChange(bounds: Rect) {
            val width = bounds.width() * scale
            val height = bounds.height() * scale
            val left = bounds.exactCenterX() - width / 2f
            val top = bounds.exactCenterY() - height / 2f
            drawable?.setBounds(
                left.roundToInt(),
                top.roundToInt(),
                (left + width).roundToInt(),
                (top + height).roundToInt(),
            )
        }
    }

    // Measured on Pixel screenshots (issue #6): darker in the drawer than on the home screen
    private fun flatIconColor(bar: Bar): ColorToken = when (bar) {
        Bar.HOME -> DayNightColorToken(accent1(29.0), accent1(90.0))
        Bar.DRAWER -> DayNightColorToken(accent1(18.0), accent1(91.0))
    }

    private fun accent1(lStar: Double): ColorToken =
        SwatchColorToken(Swatch.Accent1, Shade.S500).setLStar(lStar)
}
