package com.teamhub.presentation.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teamhub.domain.Project
import com.teamhub.domain.Team
import com.teamhub.domain.TeamId
import com.teamhub.presentation.WorkspaceRoute
import com.teamhub.presentation.theme.TeamHubBrandHeader

/**
 * Refined Contextual Top Bar per TH-03.5 Section 4.8:
 * - Brand identity & panel toggle
 * - Team switcher & active team context
 * - Contextual breadcrumbs
 * - Command palette trigger (Ctrl+K)
 * - Quick team settings & status badge
 */
@Composable
fun ContextualTopBar(
    team: Team,
    availableTeams: List<Team>,
    workspaceRoute: WorkspaceRoute,
    selectedProject: Project?,
    isPanelExpanded: Boolean,
    onTogglePanel: () -> Unit,
    onSwitchTeam: (TeamId) -> Unit,
    onOpenTeamSelection: () -> Unit,
    onCreateAnotherTeam: () -> Unit,
    onStartEditTeam: (Team) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onNavigateHome: () -> Unit,
    onOpenProjectDirectory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var teamMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Panel Toggle + Brand + Breadcrumbs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Panel toggle icon button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable(onClick = onTogglePanel),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isPanelExpanded) "◧" else "◨",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    TeamHubBrandHeader(emblemSize = 24.dp)

                    Text(
                        text = "/",
                        color = MaterialTheme.colorScheme.outline,
                        fontWeight = FontWeight.Light,
                    )

                    // Team Switcher Dropdown
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.clickable { teamMenuExpanded = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = team.name.value,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "▾",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = teamMenuExpanded,
                            onDismissRequest = { teamMenuExpanded = false },
                        ) {
                            availableTeams.forEach { availableTeam ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = availableTeam.name.value,
                                            fontWeight = if (availableTeam.id == team.id) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        teamMenuExpanded = false
                                        if (availableTeam.id != team.id) {
                                            onSwitchTeam(availableTeam.id)
                                        }
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Switch Team...") },
                                onClick = {
                                    teamMenuExpanded = false
                                    onOpenTeamSelection()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("+ Create Another Team") },
                                onClick = {
                                    teamMenuExpanded = false
                                    onCreateAnotherTeam()
                                },
                            )
                        }
                    }

                    // Contextual Breadcrumb Path
                    when (workspaceRoute) {
                        is WorkspaceRoute.ProjectDirectory -> {
                            Text(text = "/", color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "Projects",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        is WorkspaceRoute.ProjectOverview -> {
                            Text(text = "/", color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "Projects",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable(onClick = onOpenProjectDirectory),
                            )
                            Text(text = "/", color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = selectedProject?.name?.value ?: "Project",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        is WorkspaceRoute.ProjectEdit -> {
                            Text(text = "/", color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "Projects",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable(onClick = onOpenProjectDirectory),
                            )
                            Text(text = "/", color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "Edit Project",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        else -> Unit
                    }
                }

                // Right: Command Palette trigger + Team Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Command Palette Quick Trigger Button
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .clickable(onClick = onOpenCommandPalette)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Search & Navigate...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.background,
                            ) {
                                Text(
                                    text = "Ctrl K",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onStartEditTeam(team) },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Edit Team", style = MaterialTheme.typography.labelMedium)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Workspace Active",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
    }
}