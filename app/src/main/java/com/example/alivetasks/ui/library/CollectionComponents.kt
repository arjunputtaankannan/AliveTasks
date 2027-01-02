package com.example.alivetasks.ui.library

import com.example.alivetasks.ui.icons.ModernIcons
import com.example.alivetasks.ui.home.*
import com.example.alivetasks.ui.notes.*
import com.example.alivetasks.ui.navigation.*
import com.example.alivetasks.ui.library.*

import com.example.alivetasks.ui.common.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun LazyItemScope.CollectionEmptyState(
    message: String, actionLabel: String? = null, viewportFraction: Float = .65f,
    actionIcon: ImageVector? = null, detail: String? = null, action: () -> Unit = {}
) {
    CollectionEmptyContent(message, Modifier.fillParentMaxHeight(viewportFraction).fillMaxWidth(),
        actionLabel, actionIcon, detail, action)
}

@Composable
internal fun CollectionEmptyContent(
    message: String, modifier: Modifier, actionLabel: String? = null,
    actionIcon: ImageVector? = null, detail: String? = null, action: () -> Unit = {}
) {
    Column(
        modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Text(message, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 14.sp, textAlign = TextAlign.Center)
        if (detail != null) Text(detail, color = Muted, fontFamily = PrimaryFontFamily,
            fontSize = 12.sp, textAlign = TextAlign.Center)
        if (actionLabel != null) Command(actionLabel, icon = actionIcon, action = action)
    }
}

/** Shared summary header used by the Tasks, Projects, and Notes collections. */
@Composable
internal fun CollectionOverview(
    title: String,
    total: Int,
    counts: List<Pair<String, Int>>,
    totalLabel: String = "TOTAL ${title.uppercase()}"
) {
    val countTopInset = with(androidx.compose.ui.platform.LocalDensity.current) { 8.sp.toDp() }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(Modifier.weight(1f)) { DayThreadHeading(title) }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Heading(total.toString())
                Caption(totalLabel)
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
internal fun CollectionFilterSummary(shown: Int, labels: List<String>, clearAtEnd: Boolean = false, clear: () -> Unit) {
    if (labels.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (clearAtEnd) 0.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ModernIcons.Filter, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Text(
            "$shown shown · ${labels.joinToString(" · ")}",
            modifier = Modifier.weight(1f, fill = clearAtEnd),
            color = Muted, fontFamily = SecondaryFontFamily, fontSize = 12.sp
        )
        if (clearAtEnd) {
            ReminderClearButton("Clear view", iconSize = 20.dp, onClick = clear)
        } else {
            Box(Modifier.size(32.dp).appHapticClickable(onClick = clear), contentAlignment = Alignment.Center) {
                GlassIconFace {
                    Icon(ModernIcons.Close, "Clear view", tint = Muted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
