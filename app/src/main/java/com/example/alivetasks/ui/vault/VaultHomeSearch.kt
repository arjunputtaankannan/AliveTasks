package com.example.alivetasks.ui.vault

import com.example.alivetasks.data.crypto.FieldType
import com.example.alivetasks.data.crypto.VaultSecret
import com.example.alivetasks.ui.search.ThreadSearchMatch

internal const val UnlockSecretsSearchResult = "unlock-vault-search"

internal class VaultHomeSearch(
    val matches: (String) -> List<ThreadSearchMatch>,
    val copy: (String) -> Unit
)

internal fun VaultSecret.homeSearchCopyField() =
    fields.firstOrNull { it.type.sensitive && it.value.isNotBlank() }
        ?: fields.firstOrNull { it.type != FieldType.NOTES && it.value.isNotBlank() }

internal fun homeVaultMatches(query: String, search: VaultHomeSearch?): List<ThreadSearchMatch> =
    if (query.isBlank()) emptyList()
    else search?.matches?.invoke(query)
        ?: listOf(ThreadSearchMatch("Unlock Alive Secrets", "Vault", UnlockSecretsSearchResult))
