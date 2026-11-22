package com.example.alivetasks.ui.screens.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.Subtask
import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.screens.notes.NotesTokens

@Composable
fun TaskSheetSubtasksSection(
    subtasks: List<Subtask>,
    onSubtasksChange: (List<Subtask>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TaskUiPalette.colors
    var newSubtaskInput by remember { mutableStateOf("") }

    val doneCount = subtasks.count { it.isDone }
    val totalCount = subtasks.size
    val checklistProgress = if (totalCount > 0) doneCount.toFloat() / totalCount else 0f

    Surface(
        shape = RoundedCornerShape(NotesTokens.CardRadius),
        color = colors.cardBackground,
        border = colors.cardBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NotesTokens.Space12),
            verticalArrangement = Arrangement.spacedBy(NotesTokens.Space7)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUBTASKS & CHECKLIST",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textSecondary
                )

                if (totalCount > 0) {
                    Text(
                        text = "$doneCount of $totalCount completed (${(checklistProgress * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.actionPillBackground
                    )
                }
            }

            if (totalCount > 0) {
                LinearProgressIndicator(
                    progress = { checklistProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = colors.actionPillBackground,
                    trackColor = colors.secondaryPillBackground
                )
            }

            // Existing subtask items
            subtasks.forEachIndexed { index, st ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Custom Modern Circular Checkbox
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(NotesTokens.Space7))
                            .clickable {
                                val updated = subtasks.toMutableList()
                                updated[index] = st.copy(isDone = !st.isDone)
                                onSubtasksChange(updated)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(NotesTokens.Space7),
                            color = if (st.isDone) colors.actionPillBackground else Color.Transparent,
                            border = if (!st.isDone) BorderStroke(1.5.dp, colors.textMuted) else null,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (st.isDone) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = ModernIcons.Check,
                                        contentDescription = null,
                                        tint = colors.actionPillContent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = st.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (st.isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (st.isDone) colors.textMuted else colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            val updated = subtasks.toMutableList()
                            updated.removeAt(index)
                            onSubtasksChange(updated)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Close,
                            contentDescription = "Delete subtask",
                            tint = colors.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Quick Add Subtask Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = newSubtaskInput,
                    onValueChange = { newSubtaskInput = it },
                    placeholder = {
                        Text(
                            "+ Add a step or subtask...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (newSubtaskInput.isNotBlank()) {
                                onSubtasksChange(subtasks + Subtask(title = newSubtaskInput.trim()))
                                newSubtaskInput = ""
                            }
                        }
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (newSubtaskInput.isNotBlank()) {
                    IconButton(
                        onClick = {
                            onSubtasksChange(subtasks + Subtask(title = newSubtaskInput.trim()))
                            newSubtaskInput = ""
                        }
                    ) {
                        Icon(
                            imageVector = ModernIcons.RoundedPlus,
                            contentDescription = "Add subtask",
                            tint = colors.actionPillBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
