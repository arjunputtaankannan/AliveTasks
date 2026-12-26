package com.example.alivetasks.ui.vault

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alivetasks.ui.common.*

@Composable
internal fun VaultBottomControls(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
internal fun VaultSearchBar(
    query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier,
    placeholder: String = "Search secrets", onFocusChange: (Boolean) -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    ThreadGlassPanel(16.dp, modifier, horizontalEdgeHighlights = true) {
        BasicTextField(query, onQueryChange, singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { searchFocused = it.isFocused; onFocusChange(it.isFocused) },
            keyboardOptions = KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                autoCorrectEnabled = false, imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            cursorBrush = SolidColor(Ink),
            textStyle = TextStyle(color = Ink, fontFamily = ManropeFamily, fontSize = 14.sp),
            decorationBox = { input ->
                Row(Modifier.height(52.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), Ink)
                    Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        if (query.isEmpty()) BodyCaption(placeholder)
                        input()
                    }
                    if (searchFocused || query.isNotEmpty()) {
                        VaultIconAction(Icons.Outlined.Close, "Close search", background = false) {
                            onQueryChange("")
                            focusManager.clearFocus()
                        }
                    }
                }
            })
    }
}
