package com.example.alivetasks.ui.library
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared summary header used by the Tasks, Projects, and Notes collections. */
@Composable
internal fun CollectionOverview(title: String, total: Int, counts: List<Pair<String, Int>>) {
    val countTopInset = with(androidx.compose.ui.platform.LocalDensity.current) { 8.sp.toDp() }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) { DayThreadHeading(title) }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Heading(total.toString())
                Caption("TOTAL ${title.uppercase()}")
            }
            Column(
                Modifier.width(IntrinsicSize.Max).fillMaxHeight().padding(top = countTopInset),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                counts.forEach { (label, count) ->
                    CollectionOverviewMetric(label, count)
                }
            }
        }
    }
}

@Composable
private fun CollectionOverviewMetric(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Caption(label, Modifier.weight(1f))
        Caption(count.toString())
    }
}

/** Shows active filters and the matching row count directly under collection tabs. */
@Composable
internal fun CollectionFilterSummary(shown: Int, labels: List<String>, clearDate: (() -> Unit)? = null) {
    if (labels.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.FilterList, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Text(
            "$shown shown · ${labels.joinToString(" · ")}",
            modifier = Modifier.weight(1f, fill = false),
            color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp
        )
        if (clearDate != null) {
            HapticIconButton(onClick = clearDate, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Close, "Clear date filter", tint = Muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}
