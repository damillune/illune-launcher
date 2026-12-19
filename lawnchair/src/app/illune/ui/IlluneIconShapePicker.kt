package app.illune.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.illune.icons.IlluneIconShapes
import app.lawnchair.icons.shape.IconShape
import app.lawnchair.preferences2.asState
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.components.layout.PreferenceGroupItem
import app.lawnchair.ui.preferences.destinations.iconShapeEntries
import com.android.launcher3.R
import com.android.launcher3.util.ComponentKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val ROW_TILE = 60.dp
private val GRID_TILE = 52.dp
private val TILE_GAP = 8.dp
private val CARD_PADDING = 12.dp

/** Illune: the icon shape of one app, in its "customize icon" screen. */
fun LazyListScope.illuneIconShapeGroup(componentKey: ComponentKey) {
    item(key = "illune_icon_shape") {
        IlluneIconShapePicker(componentKey)
    }
}

/** One shape the app can take; [outline] draws it as a line (the shape chosen in the settings). */
private class ShapeChoice(
    val value: String,
    val shape: IconShape,
    val outline: Boolean = false,
    val label: @Composable () -> String,
)

private fun shapeChoices(context: Context, globalShape: IconShape, customShape: IconShape?): List<ShapeChoice> =
    buildList {
        add(ShapeChoice(IlluneIconShapes.DEFAULT, globalShape, outline = true) { stringResource(R.string.illune_icon_shape_default) })
        customShape?.let { add(ShapeChoice(it.toString(), it) { stringResource(R.string.custom) }) }
        // Same list as the icon shape settings; the first one is the system shape
        iconShapeEntries(context).forEachIndexed { index, entry ->
            add(
                ShapeChoice(
                    value = if (index == 0) IlluneIconShapes.SYSTEM else entry.value.toString(),
                    shape = entry.value,
                    label = entry.label,
                ),
            )
        }
    }

@Composable
private fun IlluneIconShapePicker(componentKey: ComponentKey) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = preferenceManager2()
    val globalShape by prefs.iconShape.asState()
    val customShape by prefs.customIconShape.asState()
    var value by remember(componentKey) { mutableStateOf(IlluneIconShapes.get(context, componentKey)) }
    var grid by rememberSaveable { mutableStateOf(false) }
    val choices = remember(globalShape, customShape) { shapeChoices(context, globalShape, customShape) }
    val selected = choices.indexOfFirst { it.value == value }.coerceAtLeast(0)

    val onSelect: (String) -> Unit = { newValue ->
        if (newValue != value) {
            value = newValue
            scope.launch(Dispatchers.IO) {
                IlluneIconShapes.set(context, componentKey, newValue)
            }
        }
    }

    Column {
        Spacer(modifier = Modifier.requiredHeight(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(start = 32.dp, end = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.illune_icon_shape_heading),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = { grid = !grid }) {
                Text(stringResource(if (grid) R.string.illune_icon_shape_show_row else R.string.illune_icon_shape_show_grid))
            }
        }
        PreferenceGroupItem {
            Column(
                modifier = Modifier
                    .animateContentSize()
                    .padding(vertical = 16.dp),
            ) {
                if (grid) {
                    ShapeGrid(choices, selected, onSelect)
                } else {
                    ShapeRow(choices, selected, onSelect)
                }
                Text(
                    text = choices[selected].label(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ShapeRow(choices: List<ShapeChoice>, selected: Int, onSelect: (String) -> Unit) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selected - 1).coerceAtLeast(0))
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = CARD_PADDING),
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
    ) {
        itemsIndexed(choices) { index, choice ->
            ShapeTile(choice, index == selected, ROW_TILE) { onSelect(choice.value) }
        }
    }
}

@Composable
private fun ShapeGrid(choices: List<ShapeChoice>, selected: Int, onSelect: (String) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val usable = maxWidth - CARD_PADDING * 2
        val columns = ((usable + TILE_GAP) / (GRID_TILE + TILE_GAP)).toInt().coerceAtLeast(4)
        Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            choices.chunked(columns).forEachIndexed { rowIndex, rowChoices ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CARD_PADDING),
                ) {
                    rowChoices.forEachIndexed { columnIndex, choice ->
                        val index = rowIndex * columns + columnIndex
                        ShapeTile(choice, index == selected, GRID_TILE) { onSelect(choice.value) }
                    }
                    // Keeps the last row in the columns of the others
                    repeat(columns - rowChoices.size) {
                        Spacer(modifier = Modifier.size(GRID_TILE))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeTile(choice: ShapeChoice, selected: Boolean, size: Dp, onClick: () -> Unit) {
    val corner by animateDpAsState(
        targetValue = if (selected) size * 0.28f else size / 2,
        label = "corner",
    )
    val background by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "background",
    )
    val label = choice.label()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        ShapeGlyph(
            iconShape = choice.shape,
            outline = choice.outline,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
private fun ShapeGlyph(iconShape: IconShape, outline: Boolean, color: Color, modifier: Modifier) {
    val path = remember(iconShape) { iconShape.getMaskPath().asComposePath() }
    Canvas(modifier = modifier) {
        val bounds = path.getBounds()
        if (bounds.width <= 0f || bounds.height <= 0f) return@Canvas
        val line = if (outline) 2.dp.toPx() else 0f
        val fit = minOf((size.width - line) / bounds.width, (size.height - line) / bounds.height)
        if (fit <= 0f) return@Canvas
        translate(
            left = (size.width - bounds.width * fit) / 2f - bounds.left * fit,
            top = (size.height - bounds.height * fit) / 2f - bounds.top * fit,
        ) {
            scale(scaleX = fit, scaleY = fit, pivot = Offset.Zero) {
                drawPath(
                    path = path,
                    color = color,
                    style = if (outline) Stroke(width = line / fit) else Fill,
                )
            }
        }
    }
}
