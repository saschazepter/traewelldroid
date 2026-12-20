package de.hbch.traewelling.ui.tag

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jcloquell.androidsecurestorage.SecureStorage
import de.hbch.traewelling.R
import de.hbch.traewelling.api.models.status.StatusVisibility
import de.hbch.traewelling.api.models.status.Tag
import de.hbch.traewelling.api.models.status.TagType
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import de.hbch.traewelling.shared.SharedValues
import de.hbch.traewelling.ui.composables.ButtonWithIconAndText
import de.hbch.traewelling.util.performResultHaptic
import de.hbch.traewelling.ui.composables.ContentDialog
import de.hbch.traewelling.ui.composables.OutlinedButtonWithIconAndText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


// Regex originated from https://github.com/Traewelling/traewelling/blob/develop/app/Http/Requests/StoreStatusTagRequest.php
val CUSTOM_KEY_REGEX = """^\w[^/\n\r%?\\<>]*$""".toRegex()
const val CUSTOM_KEY_MAX_LENGTH = 255

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusTags(
    tags: List<Tag>,
    statusId: Int,
    modifier: Modifier = Modifier,
    isOwnStatus: Boolean = false,
    defaultVisibility: StatusVisibility = StatusVisibility.PUBLIC,
    onTagsChanged: (List<Tag>) -> Unit = {}
) {
    val tagViewModel: TagViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()
    var tagFormVisible by remember { mutableStateOf(false) }
    var tagFormData by remember { mutableStateOf<Tag?>(null) }

    val currentTags = remember(statusId, tags) {
        mutableStateListOf<Tag>().also {
            it.addAll(tags)
        }
    }

    if (tagFormVisible) {
        ContentDialog(
            onDismissRequest = { tagFormVisible = false }
        ) {
            Box(
                modifier = Modifier.padding(16.dp)
            ) {
                TagForm(
                    tagData = tagFormData,
                    tagViewModel = tagViewModel,
                    statusId = statusId,
                    alreadyAddedTags = currentTags,
                    onSaveSucceeded = {
                        tagFormVisible = false
                        coroutineScope.launch {
                            tagViewModel.getTagsForStatus(statusId)?.let {
                                currentTags.clear()
                                currentTags.addAll(it)
                                onTagsChanged(it)
                            }
                        }
                    },
                    defaultVisibility = defaultVisibility
                )
            }
        }
    }

    if (currentTags.isNotEmpty() || isOwnStatus) {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isOwnStatus) {
                val addTagIcon = R.drawable.ic_add_tag
                val addTagTitle = R.string.add_tag
                val onAddTagClick: () -> Unit = {
                    tagFormData = null
                    tagFormVisible = true
                }
                if (currentTags.isEmpty()) {
                    OutlinedButtonWithIconAndText(
                        stringId = addTagTitle,
                        drawableId = addTagIcon,
                        onClick = onAddTagClick
                    )
                } else {
                    OutlinedIconButton(
                        onClick = onAddTagClick,
                        shapes = IconButtonDefaults.shapes(),
                        content = {
                            Icon(
                                painter = painterResource(id = addTagIcon),
                                contentDescription = stringResource(id = addTagTitle)
                            )
                        }
                    )
                }
            }
            currentTags.forEach {
                StatusTag(
                    tag = it,
                    isOwnTag = isOwnStatus,
                    onClick = {
                        tagFormData = it
                        tagFormVisible = true
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusTag(
    tag: Tag,
    modifier: Modifier = Modifier,
    isOwnTag: Boolean = false,
    onClick: () -> Unit = { }
) {
    val tooltipState = remember { TooltipState() }
    val scope = rememberCoroutineScope()
    val tagType = tag.type
    val isCustomTag = tagType == TagType.CUSTOM
    TooltipBox(
        tooltip = {
            Text(
                text = if (isCustomTag) {
                    tag.key
                } else {
                    stringResource(id = tagType.title)
                }
            )
        }, state = tooltipState, positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            TooltipAnchorPosition.Above, 4.dp
        )
    ) {
        AssistChip(onClick = {
            if (isOwnTag) {
                onClick()
            } else {
                scope.launch {
                    tooltipState.show()
                }
            }
        }, label = {
            val text = if (tagType.allowedValues != null) {
                stringResource(tagType.allowedValues[tag.value] ?: R.string.unknown)
            } else {
                tag.value
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.height(IntrinsicSize.Min)
            ) {
                if (isCustomTag) {
                    Text(text = tag.key)
                    VerticalDivider()
                }
                Text(
                    text = text
                )
            }
        }, modifier = modifier, leadingIcon = {
            Icon(
                painter = painterResource(id = tagType.icon), contentDescription = null
            )
        })
    }
}

@Composable
fun TagForm(
    tagData: Tag?,
    statusId: Int,
    tagViewModel: TagViewModel,
    alreadyAddedTags: List<Tag>,
    modifier: Modifier = Modifier,
    onSaveSucceeded: () -> Unit = { },
    defaultVisibility: StatusVisibility = StatusVisibility.PUBLIC
) {
    val isCreationMode = tagData == null
    val coroutineScope = rememberCoroutineScope()
    val addedTagTypes = alreadyAddedTags.map { it.type }
    val context = LocalContext.current
    val customTagsEnabled = remember {
        SecureStorage(context).getObject(
            SharedValues.SS_CUSTOM_TAGS_ENABLED, Boolean::class.java
        ) ?: false
    }
    val availableTagsToAdd = TagType.entries.filter { tagType ->
        (tagType != TagType.CUSTOM && !addedTagTypes.contains(tagType)) || (tagType == TagType.CUSTOM && customTagsEnabled)
    }
    var tagTypeSelectionVisible by remember { mutableStateOf(false) }
    var tagType by remember { mutableStateOf(tagData?.type) }
    val type = tagType
    var customKey by remember { mutableStateOf(tagData?.key ?: "") }
    val normalizedCustomKey = customKey.trim()
    val customKeyExists = alreadyAddedTags.any {
        it.key == normalizedCustomKey
    }
    val customKeyIsValid =
        !(customKeyExists && isCreationMode) && normalizedCustomKey.isNotEmpty() && normalizedCustomKey.length <= CUSTOM_KEY_MAX_LENGTH && CUSTOM_KEY_REGEX.matches(
            normalizedCustomKey
        )
    var tagValue by remember { mutableStateOf(tagData?.value) }
    val value = tagValue
    val displayedValue = if (value.isNullOrBlank()) {
        ""
    } else {
        if (type?.allowedValues != null) {
            stringResource(type.allowedValues[value] ?: R.string.unknown)
        } else {
            value
        }
    }
    var tagVisibilitySelectionVisible by remember { mutableStateOf(false) }
    var tagVisibility by remember { mutableStateOf(tagData?.visibility ?: defaultVisibility) }
    var saving by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    val canSave =
        !saving && !deleting && type != null && value?.isNotBlank() == true && (type != TagType.CUSTOM || customKeyIsValid)

    val secureStorage = remember { SecureStorage(context) }

    var defaultTagValues by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(type?.ssDefaultValKey) {
        val key = type?.ssDefaultValKey
        if (key != null) {
            withContext(Dispatchers.IO) {
                val storedArray = secureStorage.getObject(key, Array<String>::class.java)
                defaultTagValues = storedArray?.toList() ?: emptyList()
            }
        } else {
            defaultTagValues = emptyList()
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val title = if (isCreationMode) R.string.add_tag else R.string.edit_tag
            Text(
                text = stringResource(id = title),
                modifier = Modifier.weight(1f),
                style = LocalFont.current.titleLarge
            )
            AnimatedVisibility(type != null) {
                Box {
                    OutlinedIconButton(
                        onClick = {
                            tagVisibilitySelectionVisible = true
                        },
                        shapes = IconButtonDefaults.shapes(),
                        enabled = !(saving || deleting)
                    ) {
                        Icon(
                            painter = painterResource(id = tagVisibility.icon),
                            contentDescription = stringResource(id = tagVisibility.title)
                        )
                    }
                    DropdownMenu(
                        expanded = tagVisibilitySelectionVisible,
                        onDismissRequest = {
                            tagVisibilitySelectionVisible = false
                        }) {
                        StatusVisibility.entries.forEach {
                            DropdownMenuItem(text = {
                                Text(
                                    text = stringResource(id = it.title)
                                )
                            }, leadingIcon = {
                                Icon(
                                    painter = painterResource(id = it.icon),
                                    contentDescription = null
                                )
                            }, onClick = {
                                tagVisibility = it
                                tagVisibilitySelectionVisible = false
                            })
                        }
                    }
                }
            }

        }
        if (isCreationMode && availableTagsToAdd.isEmpty()) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                text = stringResource(R.string.all_tags_already_added),
                textAlign = TextAlign.Center
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.padding(top = 8.dp, end = 8.dp)
                ) {
                    if (type == null) {
                        OutlinedButtonWithIconAndText(
                            stringId = R.string.select_tag_type,
                            drawableId = R.drawable.ic_add_tag,
                            onClick = { tagTypeSelectionVisible = true }
                        )
                    } else {
                        OutlinedIconButton(
                            onClick = { tagTypeSelectionVisible = true },
                            shapes = IconButtonDefaults.shapes(),
                            enabled = !(saving || deleting || !isCreationMode)
                        ) {
                            Icon(
                                painter = painterResource(id = type.icon),
                                contentDescription = stringResource(id = type.title)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = tagTypeSelectionVisible,
                        onDismissRequest = { tagTypeSelectionVisible = false }
                    ) {
                        availableTagsToAdd.forEach {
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
                                    tagType = it
                                    tagTypeSelectionVisible = false
                                }
                            )
                        }
                    }
                }
                AnimatedVisibility(type != null) {
                    TagInputField(
                        isCreationMode = isCreationMode,
                        tagType = tagType,
                        tagKey = customKey,
                        onTagKeyChange = { customKey = it },
                        tagKeyError = !customKeyIsValid && isCreationMode && customKey.isNotEmpty(),
                        displayedValue = displayedValue,
                        onTagValueChange = { tagValue = it },
                        defaultTagValues = defaultTagValues,
                        saving = saving,
                        deleting = deleting,
                    )
                }
            }
            AnimatedVisibility(tagType != null) {
                val view = LocalView.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isCreationMode) {
                        Box {}
                    } else {
                        OutlinedButtonWithIconAndText(
                            stringId = R.string.delete,
                            drawableId = R.drawable.ic_delete,
                            isLoading = deleting,
                            onClick = {
                                deleting = true
                                coroutineScope.launch {
                                    val deleted = tagViewModel.deleteTag(statusId, tagData)
                                    view.performResultHaptic(deleted)
                                    if (deleted) {
                                        onSaveSucceeded()
                                    } else {
                                        deleting = false
                                    }
                                }
                            })
                    }
                    ButtonWithIconAndText(
                        stringId = R.string.save, drawableId = R.drawable.ic_check_in, onClick = {
                            saving = true
                            val tag = Tag(
                                key = tagType?.key ?: customKey.trim(),
                                value = tagValue ?: "",
                                visibility = tagVisibility
                            )
                            coroutineScope.launch {
                                val savedTag = if (isCreationMode) {
                                    tagViewModel.createTag(statusId = statusId, tag = tag)
                                } else {
                                    tagViewModel.updateTag(statusId = statusId, tag = tag)
                                }
                                view.performResultHaptic(savedTag != null)
                                if (savedTag != null) {
                                    onSaveSucceeded()
                                } else {
                                    saving = false
                                }
                            }
                        }, isLoading = saving, isEnabled = canSave
                    )
                }
            }
        }
    }
}

@Composable
fun TagInputField(
    isCreationMode: Boolean,
    tagType: TagType?,
    tagKey: String,
    onTagKeyChange: (String) -> Unit,
    tagKeyError: Boolean,
    displayedValue: String,
    onTagValueChange: (String) -> Unit,
    defaultTagValues: List<String>,
    saving: Boolean,
    deleting: Boolean
) {
    val focusManager = LocalFocusManager.current
    val readOnly = tagType?.allowedValues != null
    val dropdownAvailable = readOnly || defaultTagValues.any {
        it.lowercase().contains(
            displayedValue.lowercase()
        )
    }
    var tagValueSelectionVisible by remember { mutableStateOf(false) }
    val anchorType = if (readOnly) {
        ExposedDropdownMenuAnchorType.PrimaryNotEditable
    } else {
        ExposedDropdownMenuAnchorType.PrimaryEditable
    }
    if (tagType != TagType.CUSTOM) {
        ExposedDropdownMenuBox(
            expanded = tagValueSelectionVisible,
            onExpandedChange = { tagValueSelectionVisible = it }) {
            OutlinedTextField(
                value = displayedValue,
                onValueChange = onTagValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(
                        type = anchorType
                    ),
                label = {
                    Text(
                        text = stringResource(id = tagType!!.title)
                    )
                },
                placeholder = {
                    if (tagType?.example != null) {
                        Text(
                            text = stringResource(id = tagType.example),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                readOnly = readOnly,
                singleLine = true,
                enabled = !(saving || deleting),
                trailingIcon = if (dropdownAvailable) {
                    {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = tagValueSelectionVisible)
                    }
                } else null)
            ExposedDropdownMenu(
                expanded = dropdownAvailable && tagValueSelectionVisible, onDismissRequest = {
                    tagValueSelectionVisible = false
                }) {
                if (tagType!!.allowedValues == null) {
                    defaultTagValues.filter {
                        it.lowercase().contains(displayedValue.lowercase())
                    }.forEach { defaultTagValue ->
                        DropdownMenuItem(text = { Text(defaultTagValue) }, onClick = {
                            onTagValueChange(defaultTagValue)
                            tagValueSelectionVisible = false
                            focusManager.clearFocus(true)
                        })
                    }
                } else {
                    tagType.allowedValues.filterKeys { key -> key != "unknown" }
                        .forEach { [key, stringRes] ->
                            DropdownMenuItem(text = {
                                Text(text = stringResource(id = stringRes))
                            }, onClick = {
                                onTagValueChange(key)
                                tagValueSelectionVisible = false
                                focusManager.clearFocus(true)
                            })
                        }
                }
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(vertical = 8.dp)
                .fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = tagKey,
                    onValueChange = onTagKeyChange,
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text = stringResource(tagType.title)
                        )
                    },
                    readOnly = readOnly,
                    singleLine = true,
                    enabled = !(saving || deleting) && isCreationMode,
                    isError = tagKeyError
                )
                OutlinedTextField(
                    value = displayedValue,
                    onValueChange = onTagValueChange,
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text = stringResource(id = R.string.value)
                        )
                    },
                    readOnly = readOnly,
                    singleLine = true,
                    enabled = !(saving || deleting)
                )
            }
            AnimatedVisibility(
                visible = tagKeyError, modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(id = R.string.tag_custom_key_invalid),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview
@Composable
private fun TagFormPreview() {
    val tagViewModel = viewModel<TagViewModel>()
    MainTheme {
        Column(
            modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val modifier = Modifier.fillMaxWidth()
            TagForm(
                tagData = null,
                statusId = 42,
                tagViewModel = tagViewModel,
                alreadyAddedTags = listOf(),
                modifier = modifier
            )
            TagForm(
                tagData = Tag(
                    key = TagType.TICKET.key!!,
                    value = "D-Ticket",
                    visibility = StatusVisibility.PRIVATE
                ),
                statusId = 42,
                tagViewModel = tagViewModel,
                alreadyAddedTags = listOf(),
                modifier = modifier
            )
        }
    }
}
