package com.example.alivetasks.data.crypto

import java.util.UUID

/** Vault-only examples. Never identify a user's records by their title or content. */
internal fun VaultContents.withSamplePairs(enabled: Boolean): VaultContents {
    if (!enabled) {
        val kept = pairs.filterNot { it.sample }
        val used = kept.mapTo(mutableSetOf()) { it.groupId }
        return copy(pairs = kept, groups = groups.filter { !it.sample || it.id in used }
            .map { if (it.sample) it.copy(sample = false) else it })
    }
    if (pairs.any { it.sample }) return this
    fun group(name: String, symbol: String, color: Int): SecretGroup {
        var title = name
        var number = 2
        while (groups.any { it.name.equals(title, ignoreCase = true) }) title = "$name ${number++}"
        return SecretGroup(UUID.randomUUID().toString(), title, symbol, color, sample = true)
    }
    val personal = group("Demo · Personal", "☀", 0)
    val studio = group("Demo · Studio", "✦", 1)
    fun pair(title: String, kind: SecretKind, group: SecretGroup?, pinned: Boolean, vararg fields: SecretField) =
        VaultSecret(UUID.randomUUID().toString(), title, kind, fields.toList(), groupId = group?.id.orEmpty(),
            pinned = pinned, sample = true)
    val examples = listOf(
        pair("Personal mail", SecretKind.EMAIL, personal, true,
            SecretField(FieldType.USERNAME, "maya@example.com"), SecretField(FieldType.PASSWORD, "Demo-Cedar-27"),
            SecretField(FieldType.WEBSITE, "example.com/mail"), SecretField(FieldType.NOTES, "Sample mailbox")),
        pair("Studio API", SecretKind.API_KEY, studio, true,
            SecretField(FieldType.KEY, "STUDIO_API"), SecretField(FieldType.VALUE, "demo_preview_token_123456789"),
            SecretField(FieldType.WEBSITE, "https://example.com/studio")),
        pair("Project links", SecretKind.WEBSITE, studio, false,
            SecretField(FieldType.WEBSITE, "example.com/preview", "Preview site"), SecretField(FieldType.WEBSITE, "example.com/docs")),
        pair("Reading list", SecretKind.WEBSITE, personal, false,
            SecretField(FieldType.WEBSITE, "example.org")),
        pair("Guest Wi-Fi", SecretKind.WIFI, null, false,
            SecretField(FieldType.PASSWORD, "Sample-Guest-42")),
        pair("Studio accounts", SecretKind.LOGIN, studio, false,
            SecretField(FieldType.USERNAME, "admin@example.com"), SecretField(FieldType.USERNAME, "guest@example.com"),
            SecretField(FieldType.PASSWORD, "Demo-Cloud-32"), SecretField(FieldType.PASSWORD, "Demo-Guest-64"),
            SecretField(FieldType.CONTACT, "+1 202 555 0142", "Studio phone"),
            SecretField(FieldType.EMAIL, "team@example.com"))
    )
    return copy(pairs = pairs + examples, groups = groups + personal + studio)
}
