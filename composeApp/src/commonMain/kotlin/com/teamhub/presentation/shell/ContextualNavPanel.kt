package com.teamhub.presentation.shell

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teamhub.domain.Project
import com.teamhub.presentation.WorkspaceRoute

/**
 * Contextual Navigation Panel per TH-03.5 Section 4.4:
 * - Expanded and collapsed states
 * - Workspace-first priority
 * - Context-aware destination routing
 */
@Composable
fun ContextualNavPanel(
    isExpanded: Boolean,
    workspaceRoute: WorkspaceRoute,
    selectedProject: Project?,
    onNavigateHome: () -> Unit,
    onOpenProjectDirectory: () -> Unit,
    onOpenKnowledgeDirectory: () -> Unit = {},
    onOpenCreateProjectDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val panelWidth = if (isExpanded) 220.dp else 64.dp

    Surface(
        modifier = modifier
            .width(panelWidth)
            .fillMaxHeight()
            .animateContentSize(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Main Navigation Items
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Section Title (only when expanded)
                if (isExpanded) {
                    Text(
                        text = "WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }

                // Workspace Home
                val isHomeActive = workspaceRoute is WorkspaceRoute.Home || workspaceRoute is WorkspaceRoute.Landing
                NavPanelItem(
                    icon = "⌂",
                    label = "Workspace Home",
                    isActive = isHomeActive,
                    isExpanded = isExpanded,
                    onClick = onNavigateHome,
                )

                // Projects Directory
                val isProjectsActive = workspaceRoute is WorkspaceRoute.ProjectDirectory ||
                        workspaceRoute is WorkspaceRoute.ProjectOverview ||
                        workspaceRoute is WorkspaceRoute.ProjectEdit
                NavPanelItem(
                    icon = "📁",
                    label = "Projects",
                    isActive = isProjectsActive,
                    isExpanded = isExpanded,
                    onClick = onOpenProjectDirectory,
                )

                // Knowledge Directory
                val isKnowledgeActive = workspaceRoute is WorkspaceRoute.KnowledgeDirectory ||
                        workspaceRoute is WorkspaceRoute.KnowledgeEntryView ||
                        workspaceRoute is WorkspaceRoute.KnowledgeEntryEdit
                NavPanelItem(
                    icon = "📚",
                    label = "Knowledge",
                    isActive = isKnowledgeActive,
                    isExpanded = isExpanded,
                    onClick = onOpenKnowledgeDirectory,
                )

                if (selectedProject != null && isExpanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ACTIVE PROJECT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = selectedProject.name.value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Bottom Quick Action: New Project
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                if (isExpanded) {
                    Button(
                        onClick = onOpenCreateProjectDialog,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("+ New Project")
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onOpenCreateProjectDialog),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", color = MaterialTheme.colorScheme.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavPanelItem(
    icon: String,
    label: String,
    isActive: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        androidx.compose.ui.graphics.Color.Transparent
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center,
        ) {
            Text(
                text = icon,
                fontSize = 16.sp,
                color = contentColor,
            )
            if (isExpanded) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    color = contentColor,
                )
            }
        }
    }
}