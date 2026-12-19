package app.illune.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.illune.privatespace.IllunePrivateSpace
import app.lawnchair.ui.preferences.components.controls.SwitchPreference
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import com.android.launcher3.R

/**
 * Illune's own "hide private space when locked" option, only shown when the system one
 * can't be read (before Android 16).
 */
@Composable
fun IllunePrivateSpacePreference() {
    val context = LocalContext.current
    val needed = remember { IllunePrivateSpace.needsIlluneOption(context) }
    if (!needed) return

    var hidden by remember { mutableStateOf(IllunePrivateSpace.illuneOption(context)) }
    PreferenceGroup(heading = stringResource(R.string.illune_private_space_heading)) {
        SwitchPreference(
            checked = hidden,
            onCheckedChange = {
                hidden = it
                IllunePrivateSpace.setIlluneOption(context, it)
            },
            label = stringResource(R.string.illune_private_space_hide),
            description = stringResource(R.string.illune_private_space_hide_desc),
        )
    }
}
