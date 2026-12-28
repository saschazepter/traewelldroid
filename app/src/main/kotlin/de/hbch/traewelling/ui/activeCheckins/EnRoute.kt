package de.hbch.traewelling.ui.activeCheckins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.api.models.status.Status
import de.hbch.traewelling.data.models.TagDefaultValues
import de.hbch.traewelling.shared.LoggedInUserViewModel
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.ui.composables.ApiErrorCard
import de.hbch.traewelling.ui.composables.PullToRefreshPushedBox
import de.hbch.traewelling.ui.include.status.CheckInCardViewModel
import de.hbch.traewelling.util.checkInList
import kotlinx.coroutines.launch

@Composable
fun EnRoute(
    loggedInUserViewModel: LoggedInUserViewModel,
    joinConnection: (Status) -> Unit,
    userSelectedAction: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    statusSelectedAction: (Int) -> Unit = { },
    statusDeletedAction: () -> Unit = { },
    statusEditAction: (Status) -> Unit = { }
) {
    val viewModel: ActiveCheckinsViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val checkInCardViewModel: CheckInCardViewModel = viewModel()

    val displayTagsInCard by settingsViewModel.displayTagsInCard.observeAsState(true)
    val customTagsEnabled by settingsViewModel.customTagsEnabled.observeAsState(false)
    val tagDefaultValues by settingsViewModel.tagDefaultValues.observeAsState(TagDefaultValues())
    val refreshing by viewModel.isRefreshing.observeAsState(false)
    val loadError by viewModel.loadError.observeAsState()
    val coroutineScope = rememberCoroutineScope()

    PullToRefreshPushedBox(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        isRefreshing = refreshing,
        onRefresh = {
            viewModel.getActiveCheckins()
            coroutineScope.launch {
                loggedInUserViewModel.updateCurrentStatus()
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = true
        ) {
            loadError?.let { error ->
                if (viewModel.checkIns.isEmpty()) {
                    item {
                        ApiErrorCard(
                            error = error,
                            onRetry = { viewModel.getActiveCheckins() }
                        )
                    }
                }
            }
            checkInList(
                viewModel.checkIns,
                checkInCardViewModel,
                loggedInUserViewModel,
                displayTagsInCard,
                customTagsEnabled,
                tagDefaultValues,
                joinConnection,
                statusSelectedAction = statusSelectedAction,
                statusEditAction = statusEditAction,
                statusDeletedAction = statusDeletedAction,
                userSelectedAction = userSelectedAction
            )
        }
    }
}
