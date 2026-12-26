package com.example.alivetasks.ui.notes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.ui.common.*
import org.json.JSONArray

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
internal fun noteReadingFont(weight: FontWeight = FontWeight.Normal): FontFamily =
    if (android.os.Build.VERSION.SDK_INT >= 26) remember(weight) {
        FontFamily(Font(com.example.alivetasks.R.font.manrope_variable, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))))
    } else ManropeFamily

@Composable
internal fun NoteDetailLink(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, open: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(HomeControlRadius)).appHapticClickable(onClick = open).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Accent, modifier = Modifier.size(18.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp)
            Icon(Icons.Outlined.ArrowOutward, null, tint = Accent, modifier = Modifier.size(13.dp))
        }
    }
    TasksDivider()
}

internal fun Note.links(): Set<String> = buildSet {
    taskId?.let(::add)
    runCatching { JSONArray(taskIdsJson ?: "[]") }.getOrNull()?.let { ids ->
        for (i in 0 until ids.length()) add(ids.optString(i))
    }
}
