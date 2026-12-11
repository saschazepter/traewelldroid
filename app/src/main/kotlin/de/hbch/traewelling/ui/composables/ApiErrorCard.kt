package de.hbch.traewelling.ui.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.hbch.traewelling.R
import de.hbch.traewelling.api.ApiError
import de.hbch.traewelling.api.ApiErrorReporter
import de.hbch.traewelling.api.ApiErrorType
import de.hbch.traewelling.theme.LocalFont
import de.hbch.traewelling.theme.MainTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
fun ApiErrorCard(
    error: ApiError,
    modifier: Modifier = Modifier,
    generalMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    var internalExpanded by remember(error) { mutableStateOf(false) }
    val isExpanded = expanded ?: internalExpanded
    val toggleExpanded: () -> Unit = {
        val next = !isExpanded
        if (onExpandedChange != null) {
            onExpandedChange(next)
        } else {
            internalExpanded = next
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = generalMessage ?: stringResource(error.type.messageResId),
                    style = LocalFont.current.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.dismiss),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            if (error.hasDetails) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = toggleExpanded)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            if (isExpanded) R.string.error_hide_details else R.string.error_show_details
                        ),
                        style = LocalFont.current.labelMedium,
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                error.httpCode?.let { code ->
                                    Text(
                                        text = "HTTP $code",
                                        style = LocalFont.current.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                error.exceptionName?.let { exception ->
                                    Text(
                                        text = "Exception: $exception",
                                        style = LocalFont.current.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                error.message?.let { message ->
                                    Text(
                                        text = "Message: $message",
                                        style = LocalFont.current.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                error.responseBody?.let { body ->
                                    Text(
                                        text = "Response: $body",
                                        style = LocalFont.current.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (onRetry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButtonWithIconAndText(
                        stringId = R.string.retry,
                        drawableId = R.drawable.ic_refresh,
                        onClick = onRetry,
                    )
                }
            }
        }
    }
}

@Composable
fun ApiErrorBanner(
    modifier: Modifier = Modifier,
) {
    val currentError by ApiErrorReporter.currentError.collectAsState()
    var lastShownError by remember { mutableStateOf<ApiError?>(null) }
    if (currentError != null) {
        lastShownError = currentError
    }
    var expanded by remember(currentError) { mutableStateOf(false) }

    LaunchedEffect(currentError, expanded) {
        if (currentError != null && !expanded) {
            delay(8.seconds)
            ApiErrorReporter.dismiss()
        }
    }

    AnimatedVisibility(
        visible = currentError != null,
        modifier = modifier,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        lastShownError?.let { error ->
            ApiErrorCard(
                error = error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                onDismiss = ApiErrorReporter::dismiss,
                expanded = expanded,
                onExpandedChange = { expanded = it },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewApiErrorCardCollapsed() {
    MainTheme {
        ApiErrorCard(
            error = ApiError(
                type = ApiErrorType.NO_INTERNET,
                exceptionName = "UnknownHostException",
                message = "Unable to resolve host \"traewelling.de\": No address associated with hostname",
            ),
            modifier = Modifier.padding(16.dp),
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewApiErrorCardExpanded() {
    MainTheme {
        ApiErrorCard(
            error = ApiError(
                type = ApiErrorType.SERVER_ERROR,
                httpCode = 502,
                message = "Bad Gateway",
                responseBody = "{\"message\":\"Upstream timetable service unavailable\"}",
            ),
            modifier = Modifier.padding(16.dp),
            onDismiss = {},
            expanded = true,
        )
    }
}
