package com.example.alivetasks.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Caption(title, Modifier.padding(horizontal = 12.dp).semantics { heading() })
        ThreadGlassPanel(16.dp, Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
internal fun SettingsItemRow(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    description: String? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = if (compact) 24.dp else StandardTouchTarget)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = supportingAccent(Tile))
        }
        Column(Modifier.weight(1f).padding(vertical = if (description == null) 0.dp else 6.dp)) {
            Text(label, color = Ink, fontFamily = PrimaryFontFamily, fontSize = 14.sp,
                lineHeight = 20.sp, letterSpacing = 0.sp)
            description?.let { BodyCaption(it) }
        }
        trailing()
    }
}
