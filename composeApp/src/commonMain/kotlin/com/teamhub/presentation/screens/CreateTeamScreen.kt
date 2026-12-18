package com.teamhub.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.teamhub.domain.DraftComparison
import com.teamhub.domain.TeamDraftPayload
import com.teamhub.presentation.SaveStatus
import com.teamhub.presentation.TeamHubState
import com.teamhub.presentation.theme.TeamHubBrandHeader

@Composable
fun CreateTeamScreen(
    state: TeamHubState.CreateTeam,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    onAcceptRecovery: () -> Unit = {},
    onDiscardRecovery: () -> Unit = {},
    onInspectDiff: () -> Unit = {},
    onCloseDiffDialog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth(),
            ) {
                // Header with Autosave Status indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Establish Team Identity",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Set up your team's persistent operating space.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Autosave indicator badge
                    AutosaveIndicator(saveStatus = state.saveStatus)
                }

                // Recoverable Draft Banner
                if (state.showRecoveryBanner && state.recoveredDraft != null) {
                    val payload = TeamDraftPayload.fromJson(state.recoveredDraft.payloadJson)
                    Spacer(modifier = Modifier.height(16.dp))
                    DraftRecoveryBanner(
                        draftName = payload.name.ifBlank { "Untitled Draft" },
                        onAccept = onAcceptRecovery,
                        onInspectDiff = onInspectDiff,
                        onDiscard = onDiscardRecovery,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
                OutlinedTextField(
                    value = state.nameInput,
                    onValueChange = onNameChange,
                    label = { Text("Team Name *") },
                    placeholder = { Text("e.g. Apollo Builders") },
                    isError = state.validationError != null,
                    supportingText = {
                        state.validationError?.let {
                            Text(text = it, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.descriptionInput,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("What is this team building?") },
                    minLines = 3,
                    maxLines = 4,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !state.isSubmitting,
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onSubmit,
                        enabled = !state.isSubmitting,
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.height(18.dp).width(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("Create Team")
                        }
                    }
                }
            }
        }
    }

    // Difference Inspection Dialog
    if (state.inspectionComparison != null) {
        DraftDiffDialog(
            comparison = state.inspectionComparison,
            onApply = {
                onAcceptRecovery()
                onCloseDiffDialog()
            },
            onDismiss = onCloseDiffDialog,
        )
    }
}

@Composable
private fun AutosaveIndicator(saveStatus: SaveStatus) {
    val (statusText, color) = when (saveStatus) {
        is SaveStatus.Idle -> "" to MaterialTheme.colorScheme.onSurfaceVariant
        is SaveStatus.UnsavedChanges -> "Unsaved changes" to MaterialTheme.colorScheme.tertiary
        is SaveStatus.Saving -> "Saving draft..." to MaterialTheme.colorScheme.primary
        is SaveStatus.Saved -> "Draft saved" to MaterialTheme.colorScheme.outline
        is SaveStatus.Error -> "Autosave failed" to MaterialTheme.colorScheme.error
    }

    if (statusText.isNotEmpty()) {
        Box(
            modifier = Modifier
                .background(
                    color = color.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun DraftRecoveryBanner(
    draftName: String,
    onAccept: () -> Unit,
    onInspectDiff: () -> Unit,
    onDiscard: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Unfinished Draft Recovered",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "An in-progress team draft (\"$draftName\") was found from your previous session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onAccept,
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                ) {
                    Text("Resume Draft", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onInspectDiff,
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                ) {
                    Text("Compare Diff", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onDiscard,
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                ) {
                    Text(
                        "Discard",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftDiffDialog(
    comparison: DraftComparison,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Draft Comparison Inspection", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "Compare changes between your current form input and the recovered draft.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (comparison.differences.isEmpty()) {
                    Text(
                        text = "No differences found. The current form values match the draft.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    comparison.differences.forEach { diff ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(6.dp),
                                )
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "Field: ${diff.fieldName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Committed Value: ${diff.committedValue?.ifBlank { "<empty>" } ?: "<none>"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Recovered Draft: ${diff.draftValue?.ifBlank { "<empty>" } ?: "<none>"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onApply) {
                Text("Apply Draft")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        },
    )
}
