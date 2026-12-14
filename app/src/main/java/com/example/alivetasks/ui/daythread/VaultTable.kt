package com.example.alivetasks.ui.daythread

import android.icu.text.Collator
import android.icu.text.RuleBasedCollator
import android.net.Uri
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.crypto.FieldType
import com.example.alivetasks.data.crypto.SecretField
import com.example.alivetasks.data.crypto.VaultSecret

internal fun SecretField.linkUri(): Uri? {
    val input = value.trim()
    if (input.isEmpty()) return null
    return when (type) {
        FieldType.WEBSITE -> safeWebsite(input)
        FieldType.EMAIL, FieldType.USERNAME -> if (android.util.Patterns.EMAIL_ADDRESS.matcher(input).matches())
            Uri.fromParts("mailto", input, null) else null
        FieldType.CONTACT -> Uri.fromParts("tel", input, null)
        else -> null
    }
}

internal fun SecretField.displayText(show: Boolean, uri: Uri?): String = when {
    type.sensitive && !show -> "••••••••"
    uri != null -> "${displayName.ifBlank { value }} ↗"
    else -> value
}

internal data class VaultColumn(val label: String, val type: FieldType?, val index: Int, val width: Dp)

private val favoriteColumn = VaultColumn("Favorite", null, 0, 104.dp)
private val groupColumn = VaultColumn("Group", null, 0, 128.dp)

private fun VaultColumn.metadata(pair: VaultSecret, groupName: String?): String = when (this) {
    favoriteColumn -> if (pair.pinned) "Yes" else "No"
    groupColumn -> groupName?.trim().orEmpty().ifBlank { "Ungrouped" }
    else -> error("Expected a metadata column")
}

// Filtering can rename "Username 1" to "Username" without changing the field.
internal fun VaultColumn.matchesColumn(other: VaultColumn?): Boolean =
    if (type == null) this == other else other != null && type == other.type && index == other.index

internal fun tableComparator(): Comparator<String> {
    val collator = Collator.getInstance()
    if (collator is RuleBasedCollator) collator.setNumericCollation(true)
    return Comparator { a, b -> collator.compare(a, b) }
}

internal fun vaultColumns(pairs: List<VaultSecret>, includeGroup: Boolean): List<VaultColumn> {
    val counts = mutableMapOf<FieldType, Int>()
    pairs.forEach { pair ->
        pair.fields.groupingBy { it.type }.eachCount().forEach { (type, count) ->
            counts[type] = maxOf(counts[type] ?: 0, count)
        }
    }
    return buildList {
        for (type in FieldType.entries) {
            val count = counts[type] ?: continue
            repeat(count) { index ->
                val title = if (count == 1) type.label else type.label + " " + (index + 1)
                add(VaultColumn(title, type, index, if (type == FieldType.NOTES) 232.dp else 168.dp))
            }
        }
        if (includeGroup) add(groupColumn)
        add(favoriteColumn)
    }
}

private val titleWidth = 120.dp

@Composable
internal fun TableLegend(modifier: Modifier) {
    Text("Hold to copy",
        modifier, color = Muted, fontFamily = ManropeFamily, fontSize = 12.sp, lineHeight = 16.sp)
}

@Composable
internal fun VaultTableHeader(
    columns: List<VaultColumn>, scroll: ScrollState, order: Int,
    active: VaultColumn?, sort: (VaultColumn?) -> Unit
) {
    ThreadGlassPanel(HomeControlRadius, horizontalEdgeHighlights = true) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TableLabel("Title", titleWidth, if (active == null) order else 0) { sort(null) }
            Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                columns.forEach { column ->
                    TableLabel(column.label, column.width, if (column.matchesColumn(active)) order else 0) { sort(column) }
                }
            }
        }
    }
}

@Composable
private fun TableLabel(text: String, width: Dp, order: Int, sort: () -> Unit) {
    Row(
        Modifier.width(width).heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius))
            .semantics {
                stateDescription = when (order) {
                    1 -> "Ascending"
                    2 -> "Descending"
                    else -> "Unsorted"
                }
            }
            .appHapticClickable(role = Role.Button, onClick = sort)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, Modifier.weight(1f, fill = false), color = Ink, fontFamily = ManropeFamily,
            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(when (order) {
            1 -> Icons.Outlined.ArrowUpward
            2 -> Icons.Outlined.ArrowDownward
            else -> Icons.Outlined.UnfoldMore
        }, null, Modifier.size(16.dp), tint = if (order in 1..2) Ink else Muted)
    }
}

internal fun VaultColumn.sortValue(pair: VaultSecret, groupName: String?): String? {
    if (type == null) return metadata(pair, groupName)
    val field = pair.fields.asSequence().filter { it.type == type }.elementAtOrNull(index) ?: return null
    val text = if (field.displayName.isNotBlank() && field.linkUri() != null) field.displayName else field.value
    return text.trim().ifEmpty { null }
}

@Composable
internal fun VaultTableRow(
    pair: VaultSecret, columns: List<VaultColumn>, scroll: ScrollState, group: String?,
    show: Boolean, expanded: Boolean, copy: (String, String) -> Unit, openSite: (Uri) -> Unit,
    toggle: () -> Unit
) {
    val fields = remember(pair.fields) { pair.fields.groupBy { it.type } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TableCell(titleWidth, pair.name, pair.name, "Title", copy, toggle, expanded = expanded)
        Row(Modifier.weight(1f).horizontalScroll(scroll)) {
            columns.forEach { column ->
                val field = column.type?.let { fields[it]?.getOrNull(column.index) }
                val uri = remember(field) { field?.linkUri() }
                val raw = if (column.type == null) column.metadata(pair, group) else field?.value.orEmpty()
                val display = field?.displayText(show, uri) ?: raw
                TableCell(column.width, display, raw, column.label, copy,
                    if (uri == null) toggle else ({ openSite(uri) }), link = uri != null)
            }
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = Muted.copy(alpha = .22f))
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TableCell(
    width: Dp, display: String, raw: String, label: String, copy: (String, String) -> Unit,
    tap: () -> Unit, link: Boolean = false, expanded: Boolean? = null
) {
    val action = if (raw.isEmpty()) Modifier else Modifier.clip(RoundedCornerShape(8.dp))
        .combinedClickable(onClick = tap, onLongClickLabel = "Copy $label", onLongClick = { copy(raw, label) })
    Row(Modifier.width(width).heightIn(min = 52.dp).then(action),
        verticalAlignment = Alignment.CenterVertically) {
        if (expanded == null) Box(Modifier.width(.5.dp).height(32.dp).background(Muted.copy(alpha = .22f)))
        Spacer(Modifier.width(8.dp))
        Text(display.ifEmpty { "—" }, Modifier.weight(1f),
            color = when { link -> Accent; raw.isEmpty() -> Muted; else -> Ink },
            fontFamily = if (expanded != null) ManropeFamily else PlexMonoFamily,
            fontSize = 13.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            textDecoration = if (link) TextDecoration.Underline else null)
        if (expanded != null) Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            if (expanded) "Collapse" else "Expand", Modifier.size(16.dp), Muted)
        Spacer(Modifier.width(8.dp))
    }
}
