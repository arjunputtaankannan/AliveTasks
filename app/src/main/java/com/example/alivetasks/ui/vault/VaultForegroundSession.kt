package com.example.alivetasks.ui.vault

import javax.crypto.SecretKey

// Owned by AppHost and discarded when its activity stops.
internal class VaultForegroundSession {
    var key: SecretKey? = null
}
