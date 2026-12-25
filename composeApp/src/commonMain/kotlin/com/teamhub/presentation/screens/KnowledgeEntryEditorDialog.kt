package com.teamhub.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.teamhub.domain.KnowledgeCategory

@Composable
fun KnowledgeEntryEditorDialog(
    title: String,
    dialogTitle: String,
    content: String,
    selectedCategory: KnowledgeCategory?,
    validationError: String? = null,
    isSubmitting: Boolean = false,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onCategoryChange: (KnowledgeCategory?) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = dialogTitle,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Knowledge entries belong exclusively to this team, independent of any project.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title (max 120 chars)") },
                    isError = validationError != null,
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                )
                // Category selection chips
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KnowledgeCategory.entries.take(3).forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    if (selectedCategory == category) {
                                        onCategoryChange(null)
                                    } else {
                                        onCategoryChange(category)
                                    }
                                },
                                label = { Text(category.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KnowledgeCategory.entries.drop(3).forEach { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    if (selectedCategory == category) {
                                        onCategoryChange(null)
                                    } else {
                                        onCategoryChange(category)
                                    }
                                },
                                label = { Text(category.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = onContentChange,
                    label = { Text("Content (max 5000 chars)") },
                    isError = validationError != null,
                    minLines = 4,
                    maxLines = 10,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                )
                if (validationError != null) {
                    Text(
                        text = validationError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !isSubmitting && title.isNotBlank(),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(16.dp).padding(end = 8.dp),
                        strokeWidth = 2.dp,
                    )
                }
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
            ) {
                Text("Cancel")
            }
        },
    )
}