package com.example.alivetasks.ui.common
import com.example.alivetasks.R

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.data.model.Task

/** Compact shared task summary for screens that need a simple card representation.
 * Use the existing Task entity as the single source of task fields.
 */
@Composable
fun TaskSummaryCard(
    task: Task,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val due = task.dueStartDate ?: task.dueEndDate
    Card(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(task.taskName, style = MaterialTheme.typography.titleMedium)
            task.taskDescription?.takeIf(String::isNotBlank)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            val dueLabel = due ?: stringResource(R.string.task_no_due_date)
            Text(stringResource(R.string.task_status_and_due, task.status, dueLabel),
                style = MaterialTheme.typography.labelMedium)
        }
    }
}
