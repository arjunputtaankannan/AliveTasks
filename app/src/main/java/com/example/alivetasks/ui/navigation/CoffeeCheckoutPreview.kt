package com.example.alivetasks.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alivetasks.ui.common.FActionButton
import com.example.alivetasks.ui.common.Ink
import com.example.alivetasks.ui.common.ThreadAlertDialog
import com.example.alivetasks.ui.icons.ModernIcons

private val coffeeAmounts = listOf("$3", "$5", "$10")

// TODO: Once the AliveTasks Buy Me a Coffee page is live, replace this demo with its public
// checkout link from both Library entry points. Let Buy Me a Coffee handle payment and confirmation.
@Composable
internal fun CoffeeCheckoutPreview(dismiss: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf(coffeeAmounts.first()) }
    var completed by rememberSaveable { mutableStateOf(false) }
    ThreadAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(if (completed) "Thanks for supporting AliveTasks!" else "Buy me a coffee") },
        text = {
            if (completed) {
                Text("Your $amount USD demo checkout is complete. No payment was taken.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose a one-time tip in USD to support AliveTasks.")
                    LibraryTabs(coffeeAmounts, amount, choose = { amount = it })
                    Text("Demo checkout. No payment will be taken.")
                }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FActionButton(
                    if (completed) "Done" else "Preview $amount payment",
                    modifier = Modifier.fillMaxWidth(),
                    icon = ModernIcons.Coffee
                ) {
                    if (completed) dismiss() else completed = true
                }
                if (!completed) {
                    TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = Ink) }
                }
            }
        }
    )
}
