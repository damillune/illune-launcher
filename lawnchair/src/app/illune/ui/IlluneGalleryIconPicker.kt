package app.illune.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.illune.icons.IlluneGalleryIcons
import app.lawnchair.data.iconoverride.IconOverrideRepository
import app.lawnchair.icons.picker.IconPickerItem
import app.lawnchair.icons.picker.IconType
import app.lawnchair.ui.preferences.components.controls.ClickablePreference
import app.lawnchair.ui.preferences.components.layout.preferenceGroupItems
import com.android.launcher3.LauncherAppState
import com.android.launcher3.R
import com.android.launcher3.util.ComponentKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lets the user pick a picture of the gallery as the icon of [componentKey].
 * Returns the function that opens the system photo picker.
 */
@Composable
fun rememberIlluneGalleryIconPicker(componentKey: ComponentKey, label: String): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = withContext(Dispatchers.IO) { IlluneGalleryIcons.save(context, uri) }
            if (name == null) {
                Toast.makeText(context, R.string.illune_icon_gallery_error, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val repo = IconOverrideRepository.INSTANCE.get(context)
            repo.setOverride(
                componentKey,
                IconPickerItem(
                    packPackageName = IlluneGalleryIcons.PACK,
                    drawableName = name,
                    label = label,
                    type = IconType.Normal,
                ),
            )
            withContext(Dispatchers.IO) {
                LauncherAppState.getInstance(context).model.onAppIconChanged(
                    componentKey.componentName.packageName,
                    componentKey.user,
                )
                val used = repo.overridesMap.values
                    .filter { it.packPackageName == IlluneGalleryIcons.PACK }
                    .map { it.drawableName }
                IlluneGalleryIcons.deleteUnused(context, used)
            }
            (context as? Activity)?.let {
                it.setResult(Activity.RESULT_OK)
                it.finish()
            }
        }
    }
    return {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

/** The "From the gallery" group of the icon picker. */
fun LazyListScope.illuneGalleryIconGroup(onClick: () -> Unit) {
    preferenceGroupItems(
        count = 1,
        isFirstChild = false,
        heading = { stringResource(R.string.illune_icon_gallery_heading) },
    ) {
        ClickablePreference(
            label = stringResource(R.string.illune_icon_gallery_pick),
            subtitle = stringResource(R.string.illune_icon_gallery_pick_desc),
            onClick = onClick,
        )
    }
}
