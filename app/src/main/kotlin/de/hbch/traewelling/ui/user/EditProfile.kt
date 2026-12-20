package de.hbch.traewelling.ui.user

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiResult
import de.hbch.traewelling.api.models.status.AllowedPersonsToCheckIn
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.user.ProfileLink
import de.hbch.traewelling.api.models.user.ProfileLinkType
import de.hbch.traewelling.api.models.user.SaveUserSettings
import de.hbch.traewelling.shared.SettingsViewModel
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.ui.composables.OutlinedButtonWithIconAndText
import de.hbch.traewelling.ui.composables.SwitchWithIconAndText
import de.hbch.traewelling.util.performResultHaptic
import kotlinx.coroutines.launch

private data class EditableProfileLink(
    val id: Long,
    val type: ProfileLinkType,
    val url: String
)

@Composable
fun EditProfile(
    snackbarHostState: SnackbarHostState,
    manageTrustedUsers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val changesSavedMessage = stringResource(id = R.string.changes_saved)

    val settingsViewModel: SettingsViewModel = viewModel()
    val userSettings by settingsViewModel.userSettings.observeAsState()

    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var nextLinkId by remember { mutableLongStateOf(0L) }
    val profileLinks = remember { mutableStateListOf<EditableProfileLink>() }
    var privateProfile by rememberSaveable { mutableStateOf(false) }
    var collectPoints by rememberSaveable { mutableStateOf(false) }
    var allowLikes by rememberSaveable { mutableStateOf(false) }
    var showHideCheckInsAfter by rememberSaveable { mutableStateOf(false) }
    var hideCheckInsAfter by rememberSaveable { mutableStateOf("") }
    var defaultStatusVisibility by rememberSaveable { mutableStateOf(StatusVisibility.PUBLIC) }
    var defaultStatusVisibilitySelectionVisible by remember { mutableStateOf(false) }
    var defaultMastodonVisibility by rememberSaveable { mutableStateOf(StatusVisibility.PUBLIC) }
    var defaultMastodonVisibilitySelectionVisible by remember { mutableStateOf(false) }
    var allowedPersonsToCheckIn by rememberSaveable { mutableStateOf(AllowedPersonsToCheckIn.FORBIDDEN) }
    var allowedPersonsToCheckInSelectionVisible by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var formErrorString by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        settingsViewModel.loadSettings(context)
    }

    LaunchedEffect(userSettings) {
        val settings = userSettings
        if (settings != null) {
            username = settings.username
            displayName = settings.displayName
            email = settings.email
            bio = settings.bio ?: ""
            profileLinks.clear()
            settings.profileLinks.orEmpty().forEach { link ->
                profileLinks.add(
                    EditableProfileLink(
                        id = nextLinkId++,
                        type = link.type.takeIf { it != ProfileLinkType.UNKNOWN } ?: ProfileLinkType.WEBSITE,
                        url = link.url
                    )
                )
            }
            privateProfile = settings.privateProfile
            collectPoints = settings.pointsEnabled
            allowLikes = settings.likesEnabled
            showHideCheckInsAfter = settings.privacyHideDays > 0
            hideCheckInsAfter = settings.privacyHideDays.toString()
            defaultStatusVisibility = settings.defaultStatusVisibility
            defaultMastodonVisibility = settings.mastodonVisibility ?: StatusVisibility.PUBLIC
            allowedPersonsToCheckIn = settings.allowedPersonsToCheckIn
        }
    }

    val formModifier = Modifier.fillMaxWidth()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            modifier = formModifier,
            singleLine = true,
            maxLines = 1,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_user_mention),
                    contentDescription = null
                )
            },
            placeholder = {
                Text(
                    text = stringResource(id = R.string.input_username)
                )
            },
            label = {
                Text(
                    text = stringResource(id = R.string.input_username)
                )
            },
            isError = formErrorString?.contains("username") == true
        )
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            modifier = formModifier,
            singleLine = true,
            maxLines = 1,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_person),
                    contentDescription = null
                )
            },
            placeholder = {
                Text(
                    text = stringResource(id = R.string.display_name)
                )
            },
            label = {
                Text(
                    text = stringResource(id = R.string.display_name)
                )
            },
            isError = formErrorString?.contains("displayName") == true
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = formModifier,
            singleLine = true,
            maxLines = 1,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_email),
                    contentDescription = null
                )
            },
            placeholder = {
                Text(
                    text = stringResource(id = R.string.email)
                )
            },
            label = {
                Text(
                    text = stringResource(id = R.string.email)
                )
            },
            isError = formErrorString?.contains("email") == true
        )
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            modifier = formModifier,
            singleLine = false,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_quote),
                    contentDescription = null
                )
            },
            placeholder = {
                Text(
                    text = stringResource(id = R.string.bio)
                )
            },
            label = {
                Text(
                    text = stringResource(id = R.string.bio)
                )
            },
            isError = formErrorString?.contains("bio") == true
        )
        ProfileLinksEditorSection(
            links = profileLinks,
            formErrorString = formErrorString,
            onAddLink = {
                val usedTypes = profileLinks.map { it.type }.toSet()
                val nextType = ProfileLinkType.selectableEntries.firstOrNull { it !in usedTypes }
                    ?: ProfileLinkType.WEBSITE
                profileLinks.add(
                    EditableProfileLink(
                        id = nextLinkId++,
                        type = nextType,
                        url = ""
                    )
                )
            },
            onTypeChange = { index, newType ->
                profileLinks[index] = profileLinks[index].copy(type = newType)
            },
            onUrlChange = { index, newUrl ->
                profileLinks[index] = profileLinks[index].copy(url = newUrl)
            },
            onRemoveLink = { index ->
                profileLinks.removeAt(index)
            },
            modifier = formModifier
        )
        SwitchWithIconAndText(
            modifier = formModifier,
            checked = privateProfile,
            onCheckedChange = { privateProfile = it },
            drawableId = R.drawable.ic_lock,
            stringId = R.string.private_profile
        )
        SwitchWithIconAndText(
            modifier = formModifier,
            checked = collectPoints,
            onCheckedChange = { collectPoints = it },
            drawableId = R.drawable.ic_score,
            stringId = R.string.allow_points
        )
        SwitchWithIconAndText(
            modifier = formModifier,
            checked = allowLikes,
            onCheckedChange = { allowLikes = it },
            drawableId = R.drawable.ic_heart_filled,
            stringId = R.string.allow_likes
        )
        SwitchWithIconAndText(
            modifier = formModifier,
            checked = showHideCheckInsAfter,
            onCheckedChange = {
                showHideCheckInsAfter = it
            },
            drawableId = R.drawable.ic_archive,
            stringId = R.string.auto_hide_check_ins_after
        )
        AnimatedVisibility(showHideCheckInsAfter) {
            OutlinedTextField(
                value = hideCheckInsAfter,
                onValueChange = { hideCheckInsAfter = it },
                modifier = formModifier,
                singleLine = true,
                maxLines = 1,
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_archive),
                        contentDescription = null
                    )
                },
                suffix = {
                    Text(
                        text = pluralStringResource(
                            id = R.plurals.days,
                            count = hideCheckInsAfter.toIntOrNull() ?: 0
                        )
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.auto_hide_check_ins_after)
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = R.string.auto_hide_check_ins_after)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = formErrorString?.contains("privacyHideDays") == true
            )
        }
        Box {
            val statusVisibilityInteractionSource = remember { MutableInteractionSource() }
            val statusFieldPressed by statusVisibilityInteractionSource.collectIsPressedAsState()
            if (statusFieldPressed) {
                defaultStatusVisibilitySelectionVisible = true
            }

            OutlinedTextField(
                value = stringResource(defaultStatusVisibility.title),
                onValueChange = { },
                modifier = formModifier.clickable(statusVisibilityInteractionSource, null) { },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check_in),
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    Icon(
                        painter = painterResource(id = defaultStatusVisibility.icon),
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = R.string.default_visibility_check_ins)
                    )
                },
                singleLine = true,
                interactionSource = statusVisibilityInteractionSource,
                readOnly = true
            )
            DropdownMenu(
                expanded = defaultStatusVisibilitySelectionVisible,
                onDismissRequest = {
                    defaultStatusVisibilitySelectionVisible = false
                }
            ) {
                StatusVisibility.entries.forEach {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(id = it.title)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = it.icon),
                                contentDescription = null
                            )
                        },
                        onClick = {
                            defaultStatusVisibility = it
                            defaultStatusVisibilitySelectionVisible = false
                        }
                    )
                }
            }
        }
        if (userSettings?.mastodonUrl != null) {
            Box {
                val mastodonVisibilityInteractionSource = remember { MutableInteractionSource() }
                val mastodonFieldPressed by mastodonVisibilityInteractionSource.collectIsPressedAsState()
                if (mastodonFieldPressed) {
                    defaultMastodonVisibilitySelectionVisible = true
                }

                OutlinedTextField(
                    value = stringResource(defaultMastodonVisibility.title),
                    onValueChange = { },
                    modifier = formModifier.clickable(
                        mastodonVisibilityInteractionSource,
                        null
                    ) { },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_mastodon),
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        Icon(
                            painter = painterResource(id = defaultMastodonVisibility.icon),
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(id = R.string.default_visibility_mastodon)
                        )
                    },
                    singleLine = true,
                    interactionSource = mastodonVisibilityInteractionSource,
                    readOnly = true
                )
                DropdownMenu(
                    expanded = defaultMastodonVisibilitySelectionVisible,
                    onDismissRequest = {
                        defaultMastodonVisibilitySelectionVisible = false
                    }
                ) {
                    StatusVisibility.entries.filter { it.isMastodonVisibility }.forEach {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(id = it.title)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = it.icon),
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                defaultMastodonVisibility = it
                                defaultMastodonVisibilitySelectionVisible = false
                            }
                        )
                    }
                }
            }
        }
        Box {
            val allowedPersonsInteractionSource = remember { MutableInteractionSource() }
            val allowedPersonsFieldPressed by allowedPersonsInteractionSource.collectIsPressedAsState()
            if (allowedPersonsFieldPressed) {
                allowedPersonsToCheckInSelectionVisible = true
            }

            OutlinedTextField(
                value = stringResource(allowedPersonsToCheckIn.title),
                onValueChange = { },
                modifier = formModifier.clickable(allowedPersonsInteractionSource, null) { },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_train),
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    Icon(
                        painter = painterResource(id = allowedPersonsToCheckIn.icon),
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = R.string.allow_check_ins_from_others)
                    )
                },
                singleLine = true,
                interactionSource = allowedPersonsInteractionSource,
                readOnly = true
            )
            DropdownMenu(
                expanded = allowedPersonsToCheckInSelectionVisible,
                onDismissRequest = {
                    allowedPersonsToCheckInSelectionVisible = false
                }
            ) {
                AllowedPersonsToCheckIn.entries.forEach {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(id = it.title)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = it.icon),
                                contentDescription = null
                            )
                        },
                        onClick = {
                            allowedPersonsToCheckIn = it
                            allowedPersonsToCheckInSelectionVisible = false
                        }
                    )
                }
            }
        }
        OutlinedButtonWithIconAndText(
            stringId = R.string.trusted,
            modifier = formModifier,
            onClick = manageTrustedUsers,
            drawableId = R.drawable.ic_trusted
        )
        ButtonWithIconAndText(
            stringId = R.string.save,
            drawableId = R.drawable.ic_check_in,
            onClick = {
                isSaving = true
                val hideDays = if (!showHideCheckInsAfter) null else hideCheckInsAfter.toIntOrNull()
                val sanitizedLinks = profileLinks
                    .map { it.copy(url = it.url.trim()) }
                    .filter { it.url.isNotEmpty() }
                    .map { ProfileLink(name = it.type.apiValue, url = it.url) }
                coroutineScope.launch {
                    formErrorString = null
                    when (val result = settingsViewModel.saveUserSettings(
                        SaveUserSettings(
                            username,
                            displayName,
                            bio,
                            privateProfile,
                            defaultStatusVisibility.ordinal,
                            hideDays,
                            defaultMastodonVisibility.ordinal,
                            allowedPersonsToCheckIn,
                            allowLikes,
                            collectPoints,
                            email,
                            sanitizedLinks
                        )
                    )) {
                        is ApiResult.Success -> {
                            view.performResultHaptic(true)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    changesSavedMessage
                                )
                            }
                        }
                        is ApiResult.HttpError -> {
                            view.performResultHaptic(false)
                            if (result.code == 422) {
                                formErrorString = result.errorBody
                            }
                        }
                        is ApiResult.NetworkError -> {
                            view.performResultHaptic(false)
                        }
                    }
                    isSaving = false
                }
            },
            modifier = formModifier,
            isLoading = isSaving
        )
    }
}

@Composable
private fun ProfileLinksEditorSection(
    links: List<EditableProfileLink>,
    formErrorString: String?,
    onAddLink: () -> Unit,
    onTypeChange: (Int, ProfileLinkType) -> Unit,
    onUrlChange: (Int, String) -> Unit,
    onRemoveLink: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.profile_links),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FilledTonalButton(
                    onClick = onAddLink,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.add_profile_link))
                }
            }

            links.forEachIndexed { index, item ->
                key(item.id) {
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                    var platformMenuExpanded by remember { mutableStateOf(false) }
                    val hasError = formErrorString?.contains("profileLinks.$index") == true ||
                        (formErrorString?.contains("profileLinks") == true && item.url.isNotBlank())

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { platformMenuExpanded = true },
                                    shapes = ButtonDefaults.shapes(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = item.type.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(id = item.type.labelRes))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_expand_more),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = platformMenuExpanded,
                                    onDismissRequest = { platformMenuExpanded = false }
                                ) {
                                    ProfileLinkType.selectableEntries.forEach { linkType ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(text = stringResource(id = linkType.labelRes))
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    painter = painterResource(id = linkType.iconRes),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            onClick = {
                                                onTypeChange(index, linkType)
                                                platformMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onRemoveLink(index) },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_delete),
                                    contentDescription = stringResource(id = R.string.profile_link_remove),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        OutlinedTextField(
                            value = item.url,
                            onValueChange = { onUrlChange(index, it) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            maxLines = 1,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            label = {
                                Text(text = stringResource(id = R.string.profile_link_url))
                            },
                            placeholder = {
                                Text(text = item.type.placeholderUrl)
                            },
                            isError = hasError
                        )
                    }
                }
            }
        }
    }
}
