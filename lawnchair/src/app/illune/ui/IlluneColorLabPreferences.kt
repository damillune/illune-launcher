package app.illune.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.illune.drawer.IlluneColorLab
import app.illune.drawer.IlluneColorLab.Layer
import app.illune.drawer.IlluneColorLab.Palette
import app.lawnchair.preferences.PreferenceAdapter
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.components.controls.ClickablePreference
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import app.lawnchair.ui.preferences.components.controls.SliderPreference
import app.lawnchair.ui.preferences.components.controls.SwitchPreference
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import com.android.launcher3.R

/**
 * Illune: settings screen of the app drawer color lab (see [IlluneColorLab]).
 */
@Composable
fun IlluneColorLabPreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Bumped by "reset" so that every control reloads its stored value.
    var resetCount by remember { mutableIntStateOf(0) }
    val enabled = remember {
        LabAdapter(IlluneColorLab.isEnabled(context)) { IlluneColorLab.setEnabled(context, it) }
    }

    PreferenceLayout(
        label = stringResource(id = R.string.illune_color_lab_title),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
    ) {
        PreferenceGroup(description = stringResource(id = R.string.illune_color_lab_intro)) {
            SwitchPreference(
                adapter = enabled,
                label = stringResource(id = R.string.illune_color_lab_enable),
                description = stringResource(id = R.string.illune_color_lab_enable_desc),
            )
        }
        ExpandAndShrink(visible = enabled.state.value) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                key(resetCount) {
                    for (dark in listOf(false, true)) {
                        for (layer in Layer.entries) {
                            LayerGroup(layer = layer, dark = dark)
                        }
                    }
                }
                PreferenceGroup {
                    ClickablePreference(
                        label = stringResource(id = R.string.illune_color_lab_reset),
                        subtitle = stringResource(id = R.string.illune_color_lab_reset_desc),
                        confirmationText = stringResource(id = R.string.illune_color_lab_reset_confirm),
                    ) {
                        IlluneColorLab.reset(context)
                        resetCount++
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerGroup(
    layer: Layer,
    dark: Boolean,
) {
    val context = LocalContext.current
    val spec = remember(layer, dark) { IlluneColorLab.getSpec(context, layer, dark) }
    val palette = remember(layer, dark) {
        LabAdapter(spec.palette) { IlluneColorLab.setPalette(context, layer, dark, it) }
    }
    val lightness = remember(layer, dark) {
        LabAdapter(spec.lightness) { IlluneColorLab.setLightness(context, layer, dark, it) }
    }
    val opacity = remember(layer, dark) {
        LabAdapter(spec.opacity) { IlluneColorLab.setOpacity(context, layer, dark, it) }
    }

    val mode = stringResource(
        id = if (dark) R.string.illune_color_lab_dark else R.string.illune_color_lab_light,
    )
    val layerName = stringResource(
        id = when (layer) {
            Layer.COLOR -> R.string.illune_color_lab_layer_color
            Layer.BASE -> R.string.illune_color_lab_layer_base
            Layer.BACKDROP -> R.string.illune_color_lab_layer_backdrop
        },
    )

    PreferenceGroup(heading = "$mode · $layerName") {
        ListPreference(
            adapter = palette,
            entries = paletteEntries(),
            label = stringResource(id = R.string.illune_color_lab_palette),
        )
        SliderPreference(
            label = stringResource(id = R.string.illune_color_lab_lightness),
            adapter = lightness,
            valueRange = 0..100,
            step = 1,
        )
        SliderPreference(
            label = stringResource(id = R.string.illune_color_lab_opacity),
            adapter = opacity,
            valueRange = 0f..1f,
            step = 0.01f,
            showAsPercentage = true,
        )
    }
}

private fun paletteEntries(): List<ListPreferenceEntry<Palette>> = Palette.entries.map { palette ->
    ListPreferenceEntry(palette) {
        stringResource(
            id = when (palette) {
                Palette.GRAY -> R.string.illune_color_lab_palette_gray
                Palette.NEUTRAL1 -> R.string.illune_color_lab_palette_neutral1
                Palette.NEUTRAL2 -> R.string.illune_color_lab_palette_neutral2
                Palette.ACCENT1 -> R.string.illune_color_lab_palette_accent1
                Palette.ACCENT2 -> R.string.illune_color_lab_palette_accent2
                Palette.ACCENT3 -> R.string.illune_color_lab_palette_accent3
            },
        )
    }
}

/** Simple adapter for Lawnchair's preference controls, backed by the color lab storage. */
private class LabAdapter<T>(
    initial: T,
    private val save: (T) -> Unit,
) : PreferenceAdapter<T> {
    private val current = mutableStateOf(initial)
    override val state: State<T> get() = current

    override fun onChange(newValue: T) {
        current.value = newValue
        save(newValue)
    }
}
