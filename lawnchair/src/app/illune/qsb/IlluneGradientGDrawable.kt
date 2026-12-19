package app.illune.qsb

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import app.lawnchair.theme.color.tokens.ColorTokens
import com.android.launcher3.R

/**
 * Illune: the Google "G" of the Pixel Launcher search bars, in theme colors.
 *
 * Same four colors as Lawnchair's themed G (one per segment), but blended into each other
 * like on the Pixel instead of hard edges. The horizontal bar keeps a solid color.
 * Blend positions measured on Pixel screenshots (issue #6).
 */
class IlluneGradientGDrawable(context: Context) : Drawable() {

    // The four segments of the G, used as a shape mask (their own colors don't matter)
    private val mask: Drawable = requireNotNull(
        ResourcesCompat.getDrawable(context.resources, R.drawable.ic_super_g_color, context.theme),
    ).mutate()

    // Right segment, which contains the horizontal bar
    private val bar: Drawable = requireNotNull(
        ResourcesCompat.getDrawable(context.resources, R.drawable.ic_super_g_color_1, context.theme),
    ).mutate()

    private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
    private val layerBounds = RectF()
    private val colors: IntArray
    private val positions: FloatArray
    private var drawableAlpha = 255

    init {
        val right = ColorTokens.QsbIconTintPrimary.resolveColor(context)
        val bottom = ColorTokens.QsbIconTintSecondary.resolveColor(context)
        val left = ColorTokens.QsbIconTintTertiary.resolveColor(context)
        val top = ColorTokens.QsbIconTintQuaternary.resolveColor(context)
        bar.setTint(right)

        // Angle in degrees, clockwise from 3 o'clock (the G opening is around 310-360)
        val stops = listOf(
            0f to right,
            50f to right,
            62f to mix(right, bottom, 0.30f),
            75f to mix(right, bottom, 0.85f),
            85f to bottom,
            128f to bottom,
            140f to mix(bottom, left, 0.30f),
            150f to mix(bottom, left, 0.70f),
            160f to left,
            205f to left,
            225f to mix(left, top, 0.50f),
            242f to mix(left, top, 0.85f),
            265f to top,
            322f to top,
            338f to right,
            360f to right,
        )
        colors = stops.map { it.second }.toIntArray()
        positions = stops.map { it.first / 360f }.toFloatArray()
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        mask.bounds = bounds
        bar.bounds = bounds
        layerBounds.set(bounds)
        gradientPaint.shader = SweepGradient(bounds.exactCenterX(), bounds.exactCenterY(), colors, positions)
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val outer = canvas.saveLayerAlpha(layerBounds, drawableAlpha)

        // Gradient clipped to the shape of the G
        val inner = canvas.saveLayer(layerBounds, null)
        mask.draw(canvas)
        canvas.drawRect(layerBounds, gradientPaint)
        canvas.restoreToCount(inner)

        // The horizontal bar stays a solid color (the G is drawn on a 24 x 24 grid)
        val unit = b.width() / 24f
        canvas.save()
        canvas.clipRect(b.left + 12f * unit, b.top + 10f * unit, b.right.toFloat(), b.top + 14.51f * unit)
        bar.draw(canvas)
        canvas.restore()

        canvas.restoreToCount(outer)
    }

    override fun setAlpha(alpha: Int) {
        drawableAlpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        gradientPaint.colorFilter = colorFilter
        bar.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = mask.intrinsicWidth

    override fun getIntrinsicHeight(): Int = mask.intrinsicHeight

    private companion object {
        fun mix(from: Int, to: Int, ratio: Float): Int = ColorUtils.blendARGB(from, to, ratio)
    }
}
