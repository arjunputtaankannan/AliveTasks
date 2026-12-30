package com.example.alivetasks.autofill

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.Dataset
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.example.alivetasks.data.crypto.SecretVaultAccess
import java.security.MessageDigest
import java.util.UUID

@RequiresApi(Build.VERSION_CODES.O)
class AliveAutofillService : AutofillService() {
    override fun onFillRequest(request: FillRequest, cancellationSignal: CancellationSignal, callback: FillCallback) {
        val context = request.fillContexts.lastOrNull()
        val focus = if (Build.VERSION.SDK_INT >= 29) context?.focusedId else null
        val target = context?.structure?.fillTarget(packageName, focus)
        val signature = target?.let { signingIdentity(it.packageName) }
        if (target == null || signature == null || !target.accepts(signature) || !SecretVaultAccess.hasPin(this) || cancellationSignal.isCanceled) {
            callback.onSuccess(null)
            return
        }
        val auth = Intent(this, VaultAutofillActivity::class.java).apply {
            data = Uri.parse("alive-autofill://request/${UUID.randomUUID()}")
            putExtra("package", target.packageName)
            putExtra("signature", signature)
            putExtra("host", target.host)
            putExtra("focus", focus)
            putExtra("issued", SystemClock.elapsedRealtime())
        }
        val pending = PendingIntent.getActivity(this, 0, auth,
            PendingIntent.FLAG_ONE_SHOT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Unlock Alive Secrets")
        }
        val locked = Dataset.Builder(presentation).setAuthentication(pending.intentSender)
        target.fields.forEach { locked.setValue(it.id, null) }
        callback.onSuccess(FillResponse.Builder().addDataset(locked.build()).build())
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) = callback.onSuccess()
}

internal enum class FillRole(val label: String) {
    USERNAME("Username"), PASSWORD("Password"), CARD_NUMBER("Card number"),
    CARD_EXPIRY("Expiry date"), CARD_MONTH("Expiry month"), CARD_YEAR("Expiry year"),
    CARD_CODE("Security code"), CUSTOM("Focused field")
}

internal data class FillField(val id: AutofillId, val role: FillRole, val label: String = role.label)
internal data class FillTarget(val packageName: String, val fields: List<FillField>, val host: String? = null) {
    fun accepts(signature: String) = host == null || (packageName == "com.android.chrome" &&
        signature == "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83")
}

@RequiresApi(Build.VERSION_CODES.O)
private fun AssistStructure.ViewNode.webRole(): FillRole? {
    val html = htmlInfo ?: return null
    if (!html.tag.equals("input", true)) return null
    val attrs = html.attributes.orEmpty().associate { it.first.lowercase() to it.second.lowercase() }
    val type = attrs["type"] ?: "text"
    if (type !in setOf("text", "password", "email", "tel", "number")) return null
    val hints = autofillHints.orEmpty().map { it.lowercase() } + attrs["autocomplete"].orEmpty().split(" ")
    val labels = listOf(attrs["name"], attrs["id"], attrs["label"], attrs["placeholder"], hint)
        .joinToString(" ") { it.orEmpty().toString() }.lowercase()
    return when {
        "new-password" in hints || "one-time-code" in hints -> null
        "cc-number" in hints || "creditcardnumber" in hints -> FillRole.CARD_NUMBER
        "cc-exp" in hints -> FillRole.CARD_EXPIRY
        "cc-exp-month" in hints -> FillRole.CARD_MONTH
        "cc-exp-year" in hints -> FillRole.CARD_YEAR
        "cc-csc" in hints -> FillRole.CARD_CODE
        type == "password" || "current-password" in hints || "password" in hints -> FillRole.PASSWORD
        type == "email" || "username" in hints || "email" in hints || "emailaddress" in hints ||
            Regex("""\b(user[ _-]?(name|id)?|e-?mail|login|identifier)\b""").containsMatchIn(labels) -> FillRole.USERNAME
        else -> null
    }
}

@RequiresApi(Build.VERSION_CODES.O)
private fun AssistStructure.chromeTarget(focus: AutofillId?): FillTarget? {
    if (Build.VERSION.SDK_INT < 28) return null
    data class Node(val view: AssistStructure.ViewNode, val host: String?, val form: AssistStructure.ViewNode?)
    val stack = java.util.ArrayDeque<Node>()
    val fields = mutableListOf<Pair<Node, FillField>>()
    for (i in 0 until windowNodeCount) stack.add(Node(getWindowNodeAt(i).rootViewNode, null, null))
    while (stack.isNotEmpty()) {
        val (view, inherited, parentForm) = stack.removeLast()
        val host = if (view.webDomain != null || view.webScheme != null) {
            if (!view.webScheme.equals("https", true)) continue
            view.webDomain?.lowercase()?.takeIf { it.matches(Regex("[a-z0-9.-]+")) } ?: continue
        } else inherited
        val form = if (view.htmlInfo?.tag.equals("form", true)) view else parentForm
        for (i in 0 until view.childCount) stack.add(Node(view.getChildAt(i), host, form))
        if (host == null || !view.isEnabled || view.visibility != View.VISIBLE ||
            view.autofillType != View.AUTOFILL_TYPE_TEXT) continue
        val id = view.autofillId ?: continue
        val role = view.webRole() ?: continue
        fields.add(Node(view, host, form) to FillField(id, role))
    }
    val (source, selected) = fields.singleOrNull { (node, field) ->
        if (focus != null) field.id == focus else node.view.isFocused
    } ?: return null
    fun login(role: FillRole) = role == FillRole.USERNAME || role == FillRole.PASSWORD
    val related = fields.filter { (node, field) ->
        source.form != null && node.form === source.form && node.host == source.host &&
            login(field.role) == login(selected.role)
    }.map { it.second }
    val partition = if (related.isEmpty() || related.distinctBy { it.role }.size != related.size)
        listOf(selected) else related.sortedBy { it.role.ordinal }
    return FillTarget("com.android.chrome", partition, source.host)
}

@RequiresApi(Build.VERSION_CODES.O)
internal fun AssistStructure.fillTarget(ownPackage: String, focus: AutofillId?): FillTarget? {
    val app = activityComponent?.packageName?.takeUnless { it == ownPackage } ?: return null
    if (app == "com.android.chrome") return chromeTarget(focus)
    var target: FillTarget? = null
    for (window in 0 until windowNodeCount) {
        val fields = mutableListOf<FillField>()
        var focused: FillField? = null
        val stack = java.util.ArrayDeque<AssistStructure.ViewNode>()
        stack.add(getWindowNodeAt(window).rootViewNode)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (!node.webDomain.isNullOrBlank() || node.className == "android.webkit.WebView" || node.htmlInfo != null) return null
            val id = node.autofillId
            if (id != null && node.isEnabled && node.autofillType == View.AUTOFILL_TYPE_TEXT) {
                val hints = node.autofillHints.orEmpty()
                val inputClass = node.inputType and InputType.TYPE_MASK_CLASS
                val variation = node.inputType and InputType.TYPE_MASK_VARIATION
                val nativePassword = (inputClass == InputType.TYPE_CLASS_TEXT &&
                    variation == InputType.TYPE_TEXT_VARIATION_PASSWORD) ||
                    (inputClass == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
                fun hinted(value: String) = hints.any { it.equals(value, true) }
                val fieldText = listOfNotNull(
                    node.hint?.toString(),
                    node.contentDescription?.toString(),
                    node.idEntry
                ).joinToString(" ").trim()
                val fieldTextLower = fieldText.lowercase()
                val hasCredentialLabel = listOf(
                    "user", "login", "account", "email", "password", "passcode", "secret", "token", "api key",
                    "card number", "expiry", "expiration", "security code", "cvv", "phone", "website", "recovery code"
                ).any(fieldTextLower::contains)
                val role = when {
                    hinted("password") || (hints.isEmpty() && nativePassword) -> FillRole.PASSWORD
                    hinted("username") || hinted("emailAddress") || (hints.isEmpty() &&
                        inputClass == InputType.TYPE_CLASS_TEXT && variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) ->
                        FillRole.USERNAME
                    hinted("creditCardNumber") -> FillRole.CARD_NUMBER
                    hinted("creditCardExpirationDate") -> FillRole.CARD_EXPIRY
                    hinted("creditCardExpirationMonth") -> FillRole.CARD_MONTH
                    hinted("creditCardExpirationYear") -> FillRole.CARD_YEAR
                    hinted("creditCardSecurityCode") -> FillRole.CARD_CODE
                    hasCredentialLabel -> FillRole.CUSTOM
                    else -> continue
                }
                val label = if (role == FillRole.CUSTOM) fieldText.take(60).ifBlank { role.label } else role.label
                val field = FillField(id, role, label)
                fields.add(field)
                if (node.isFocused) focused = field
            }
            for (index in 0 until node.childCount) stack.add(node.getChildAt(index))
        }
        val selected = focused ?: continue
        if (target != null) return null
        val candidates = when (selected.role) {
            FillRole.USERNAME, FillRole.PASSWORD -> fields.filter {
                it.role == FillRole.USERNAME || it.role == FillRole.PASSWORD
            }
            FillRole.CUSTOM -> listOf(selected)
            else -> fields.filter { it.role != FillRole.USERNAME && it.role != FillRole.PASSWORD && it.role != FillRole.CUSTOM }
        }
        val partition = if (candidates.distinctBy { it.role }.size == candidates.size) candidates else listOf(selected)
        target = FillTarget(app, partition.sortedBy { it.role.ordinal })
    }
    return target
}

@Suppress("DEPRECATION")
internal fun Context.signingIdentity(app: String): String? = runCatching {
    val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val info = packageManager.getPackageInfo(app, flag)
    val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
    signatures?.takeIf { it.isNotEmpty() }?.map { signature ->
        MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
    }?.sorted()?.joinToString(":")
}.getOrNull()
