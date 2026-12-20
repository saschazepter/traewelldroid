package de.hbch.traewelling.ui.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.hbch.traewelling.R
import de.hbch.traewelling.util.performSegmentTickHaptic

@Composable
fun <T> FilterChipGroup(
    modifier: Modifier = Modifier,
    chips: Map<T, String>,
    preSelection: T?,
    onSelectionChanged: (T?) -> Unit = { },
    selectionRequired: Boolean = true
) {
    var selection by rememberSaveable { mutableStateOf(preSelection) }
    val entries = chips.entries.toList()
    val view = LocalView.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        entries.forEachIndexed { index, (key, label) ->
            val isSelected = selection == key
            ToggleButton(
                checked = isSelected,
                onCheckedChange = {
                    val newSelection = if (selectionRequired || !isSelected) key else null
                    if (newSelection != selection) {
                        selection = newSelection
                        view.performSegmentTickHaptic()
                        onSelectionChanged(newSelection)
                    }
                },
                shapes = when {
                    entries.size <= 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size)
                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    index == entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = if (selectionRequired) {
                    Modifier.semantics { role = Role.RadioButton }
                } else {
                    Modifier
                }
            ) {
                if (isSelected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(ToggleButtonDefaults.IconSize)
                    )
                    Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                }
                Text(text = label)
            }
        }
    }
}
