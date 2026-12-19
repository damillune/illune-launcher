package app.illune.privatespace

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Icon
import androidx.core.content.ContextCompat
import app.lawnchair.search.adapter.SPACE
import app.lawnchair.search.adapter.START_PAGE
import app.lawnchair.search.adapter.SearchActionCompat
import app.lawnchair.search.adapter.SearchTargetCompat
import app.lawnchair.search.adapter.SearchTargetFactory
import app.lawnchair.search.algorithms.engine.SearchResult
import com.android.app.search.LayoutType
import com.android.launcher3.R

/**
 * The private space search result, shown like the Pixel Launcher: its own card right after the
 * apps (shield icon, "Private space", "Tap to open or set up"), not among the device settings.
 */
object IllunePrivateSpaceSearchCard {

    private const val ID = "illune_private_space_card"

    /** The result made by [IllunePrivateSpaceSearchProvider]. */
    fun isResult(result: SearchResult): Boolean =
        result is SearchResult.Setting && result.data.action == IllunePrivateSpaceSearchProvider.ACTION_UNLOCK

    /** The card for [isResult], if the results have one, followed by a space. */
    fun targets(context: Context, results: List<SearchResult>): List<SearchTargetCompat> {
        val result = results.firstOrNull { isResult(it) } as? SearchResult.Setting ?: return emptyList()
        val action = SearchActionCompat.Builder(ID, result.data.name)
            .setIcon(Icon.createWithAdaptiveBitmap(iconBitmap(context)))
            .setSubtitle(context.getString(R.string.illune_private_space_search_subtitle))
            .setIntent(Intent(IllunePrivateSpaceSearchProvider.ACTION_UNLOCK).setPackage(context.packageName))
            .build()
        val card = SearchTargetFactory.createSearchTarget(
            ID,
            action,
            LayoutType.ICON_HORIZONTAL_TEXT,
            SearchTargetCompat.RESULT_TYPE_REDIRECTION,
            START_PAGE,
        )
        return listOf(card, SearchTargetFactory(context).createHeaderTarget(SPACE))
    }

    /** True for the card made by [targets]. */
    fun isCard(target: SearchTargetCompat): Boolean = target.searchAction?.id == ID

    // The private space icon of Android (a shield in a circle), filling the visible icon
    private fun iconBitmap(context: Context): Bitmap {
        val size = context.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(ContextCompat.getColor(context, R.color.materialColorSurfaceContainerLowest))
        ContextCompat.getDrawable(context, R.drawable.ic_private_space_with_background)?.let { icon ->
            // An adaptive icon shows the middle two thirds of its bitmap
            val inset = size / 6
            icon.setBounds(inset, inset, size - inset, size - inset)
            icon.draw(canvas)
        }
        return bitmap
    }
}
