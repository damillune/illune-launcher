package app.illune.privatespace

import android.content.Context
import app.lawnchair.search.algorithms.data.SettingInfo
import app.lawnchair.search.algorithms.engine.SearchProvider
import app.lawnchair.search.algorithms.engine.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * When the private space is hidden and locked, searching for it offers a result that unlocks it,
 * like the Pixel Launcher.
 */
object IllunePrivateSpaceSearchProvider : SearchProvider {

    /** Handled by [IllunePrivateSpaceUnlockActivity]. */
    const val ACTION_UNLOCK = "app.illune.launcher.action.UNLOCK_PRIVATE_SPACE"

    override val id: String = "illune_private_space"

    override fun search(
        context: Context,
        query: String,
    ): Flow<List<SearchResult>> = flow {
        val results = if (IllunePrivateSpace.matchesSearch(context, query)) {
            listOf(
                SearchResult.Setting(
                    SettingInfo(
                        id = id,
                        name = IllunePrivateSpace.searchTitle(context),
                        action = ACTION_UNLOCK,
                    ),
                ),
            )
        } else {
            emptyList()
        }
        emit(results)
    }.flowOn(Dispatchers.IO)
}
