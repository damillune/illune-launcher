package app.illune.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.illune.icons.IlluneIconShapes
import app.lawnchair.preferences2.asState
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import app.lawnchair.ui.preferences.components.layout.preferenceGroupItems
import app.lawnchair.ui.preferences.destinations.IconShapePreview
import app.lawnchair.ui.preferences.destinations.iconShapeEntries
import com.android.launcher3.R
import com.android.launcher3.util.ComponentKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Illune: the icon shape of one app, in its "customize icon" screen. */
fun LazyListScope.illuneIconShapeGroup(componentKey: ComponentKey) {
    preferenceGroupItems(
        count = 1,
        isFirstChild = false,
        heading = { stringResource(R.string.illune_icon_shape_heading) },
    ) {
        IlluneIconShapePreference(componentKey)
    }
}

@Composable
private fun IlluneIconShapePreference(componentKey: ComponentKey) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var value by remember(componentKey) { mutableStateOf(IlluneIconShapes.get(context, componentKey)) }
    val customShape by preferenceManager2().customIconShape.asState()

    val entries = remember(customShape) {
        buildList {
            add(ListPreferenceEntry(IlluneIconShapes.DEFAULT) { stringResource(R.string.illune_icon_shape_default) })
            customShape?.let { shape ->
                add(
                    ListPreferenceEntry(
                        value = shape.toString(),
                        endWidget = { IconShapePreview(iconShape = shape) },
                    ) { stringResource(R.string.custom) },
                )
            }
            // Same list as the icon shape settings; the first one is the system shape
            iconShapeEntries(context).forEachIndexed { index, entry ->
                add(
                    ListPreferenceEntry(
                        value = if (index == 0) IlluneIconShapes.SYSTEM else entry.value.toString(),
                        endWidget = { IconShapePreview(iconShape = entry.value) },
                        label = entry.label,
                    ),
                )
            }
        }
    }

    ListPreference(
        entries = entries,
        value = value,
        onValueChange = { newValue ->
            value = newValue
            scope.launch(Dispatchers.IO) {
                IlluneIconShapes.set(context, componentKey, newValue)
            }
        },
        label = stringResource(R.string.illune_icon_shape_label),
    )
}
