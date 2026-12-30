package com.example.alivetasks.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable
internal fun TrayTitle(
    state: TextFieldState, label: String, placeholder: String, requester: FocusRequester,
    iconLabel: String, emoji: String?, enabled: Boolean,
    trailing: (@Composable () -> Unit)? = null,
    onIconChange: (String?) -> Unit
) {
    TrayTitleLayout(label, icon = { EmojiIconButton(emoji, iconLabel, enabled, onChange = onIconChange) }, trailing = trailing) {
        TrayInput(state, label, placeholder, requester, enabled, isTitle = true)
    }
}

@Composable
internal fun TrayInput(
    state: TextFieldState, label: String, placeholder: String, requester: FocusRequester,
    enabled: Boolean, isTitle: Boolean
) {
    val style = trayTextStyle(isTitle)
    Box(Modifier.fillMaxWidth().protectTextDrag()) {
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth().focusRequester(requester).semantics { contentDescription = label },
            enabled = enabled,
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = if (isTitle) 3 else 5),
            textStyle = style,
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = if (isTitle) ImeAction.Done else ImeAction.Default),
            decorator = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) Text(placeholder, style = style, color = Muted, maxLines = 1)
                    field()
                }
            }
        )
    }
}

@Composable
internal fun TrayTitleLayout(
    label: String, icon: @Composable () -> Unit, trailing: (@Composable () -> Unit)? = null,
    field: @Composable () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.padding(start = 56.dp), color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            icon()
            Box(Modifier.weight(1f, fill = trailing != null)) { field() }
            trailing?.invoke()
        }
    }
}

@Composable
internal fun TrayInput(
    value: String, change: (String) -> Unit, label: String, placeholder: String, enabled: Boolean,
    modifier: Modifier = Modifier, isTitle: Boolean = false, singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null
) {
    val style = trayTextStyle(isTitle)
    BasicTextField(
        value, change, modifier.fillMaxWidth().protectTextDrag().semantics { contentDescription = label },
        enabled = enabled, singleLine = singleLine, maxLines = if (singleLine) 1 else 5,
        textStyle = style, cursorBrush = SolidColor(Accent), keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        decorationBox = { field ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style, color = Muted, maxLines = 1)
                    field()
                }
                trailing?.invoke()
            }
        }
    )
}

@Composable
private fun trayTextStyle(isTitle: Boolean) = TextStyle(color = Ink, fontFamily = PrimaryFontFamily,
    fontSize = if (isTitle) 17.sp else 15.sp, lineHeight = if (isTitle) 24.sp else 22.sp)
@Composable
internal fun CaptureInput(value: String, change: (String) -> Unit, label: String, enabled: Boolean,
                         modifier: Modifier, singleLine: Boolean) {
    val style = TextStyle(color = Ink, fontFamily = PrimaryFontFamily, fontSize = if (singleLine) 17.sp else 15.sp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = Muted, fontFamily = PrimaryFontFamily, fontSize = 12.sp)
        BasicTextField(
            value, change, modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled, singleLine = singleLine, maxLines = if (singleLine) 1 else 4,
            textStyle = style, cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart) { field() }
            }
        )
    }
}



// Let the text field handle selection first. Once a long press starts, keep
// remaining drag motion out of the scrollable column and the dismissible sheet.
internal fun Modifier.protectTextDrag() = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val deadline = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (change.uptimeMillis >= deadline) {
                if (change.position != change.previousPosition) change.consume()
            } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
        }
    }
}
