package com.teamhub.presentation.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.teamhub.domain.Project
import com.teamhub.domain.ProjectId
import com.teamhub.domain.ProjectStatus

/**
 * Floating Contextual Navigation & Popovers per TH-03.5 Section 4.6:
 * - Context-sensitive project actions
 * - Appropriate positioning and dismissal
 */
@Composable
fun ContextualProjectMenu(
    expanded: Boolean,
    project: Project,
    onDismissRequest: () -> Unit,
    onOpenOverview: (ProjectId) -> Unit,
    onOpenEdit: (ProjectId) -> Unit,
    onArchiveProject: (ProjectId) -> Unit,
    onRestoreProject: (ProjectId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Open Overview",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                onClick = {
                    onDismissRequest()
                    onOpenOverview(project.id)
                },
            )

            DropdownMenuItem(
                text = { Text("Edit Project") },
                onClick = {
                    onDismissRequest()
                    onOpenEdit(project.id)
                },
            )

            HorizontalDivider()

            if (project.status == ProjectStatus.ACTIVE) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Archive Project",
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        onDismissRequest()
                        onArchiveProject(project.id)
                    },
                )
            } else {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Restore Project",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        onDismissRequest()
                        onRestoreProject(project.id)
                    },
                )
            }
        }
    }
}