package com.projectdetox.app.ui.override

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.projectdetox.app.R
import com.projectdetox.app.domain.model.OverrideUrgency
import com.projectdetox.app.ui.theme.Dimens
import com.projectdetox.app.ui.theme.ProjectDetoxTheme

@Composable
fun OverrideReasonDialog(
    onSubmit: (OverrideUrgency, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var urgency by remember { mutableStateOf<OverrideUrgency?>(null) }
    var reason by remember { mutableStateOf("") }
    var urgencyError by remember { mutableStateOf(false) }
    var reasonError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(text = stringResource(R.string.override_dialog_title))
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.RowGap),
            ) {
                Text(
                    text = stringResource(R.string.override_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.override_urgency_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OverrideUrgency.entries.forEach { level ->
                    val label = stringResource(level.labelRes())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                urgency = level
                                urgencyError = false
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = urgency == level,
                            onClick = {
                                urgency = level
                                urgencyError = false
                            },
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (urgencyError) {
                    Text(
                        text = stringResource(R.string.override_urgency_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        reasonError = false
                    },
                    label = { Text(text = stringResource(R.string.override_reason_label)) },
                    placeholder = { Text(text = stringResource(R.string.override_reason_hint)) },
                    isError = reasonError,
                    supportingText = if (reasonError) {
                        {
                            Text(text = stringResource(R.string.override_reason_error))
                        }
                    } else {
                        null
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = urgency
                    when {
                        selected == null -> urgencyError = true
                        reason.isBlank() -> reasonError = true
                        else -> onSubmit(selected, reason)
                    }
                },
            ) {
                Text(text = stringResource(R.string.override_submit))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.override_cancel))
            }
        },
    )
}

@Composable
fun OverrideUrgency.labelRes(): Int = when (this) {
    OverrideUrgency.HIGH -> R.string.override_urgency_high
    OverrideUrgency.MEDIUM -> R.string.override_urgency_medium
    OverrideUrgency.LOW -> R.string.override_urgency_low
}

@Preview(showBackground = true)
@Composable
private fun OverrideReasonDialogPreview() {
    ProjectDetoxTheme {
        OverrideReasonDialog(
            onSubmit = { _, _ -> },
            onDismiss = {},
        )
    }
}
