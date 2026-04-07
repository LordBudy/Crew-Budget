package com.ucepro.inventorycontrol.core.backup.cloud

import android.content.Intent
import android.net.Uri
import android.util.Log

private const val TAG           = "OAuthHandler"
private const val SCHEME        = "inventorycontrol"
private const val HOST          = "oauth"
private const val PATH_PREFIX   = "/yandex"

class OAuthIntentHandler {

    fun extractToken(intent: Intent): String? {
        if (intent.action != Intent.ACTION_VIEW) return null

        val uri = intent.data ?: return null
        Log.d(TAG, "Intent data = $uri")

        if (!isOurRedirect(uri)) return null

        val error = uri.queryParam("error") ?: uri.fragmentParam("error")
        if (!error.isNullOrBlank()) {
            val desc = uri.queryParam("error_description")
                ?: uri.fragmentParam("error_description")
            Log.e(TAG, "OAuth error=$error desc=$desc")
            return null
        }

        val token = parseToken(uri)
        if (token.isNullOrBlank()) {
            Log.e(TAG, "No access_token in redirect: $uri")
            return null
        }

        return token
    }

    // ---- приватные хелперы ------------------------------------------------

    private fun isOurRedirect(uri: Uri): Boolean =
        uri.scheme == SCHEME &&
                uri.host   == HOST   &&
                (uri.path ?: "").startsWith(PATH_PREFIX)

    private fun parseToken(uri: Uri): String? {
        uri.queryParam("access_token")
            ?.takeIf { it.isNotBlank() }
            ?.let { return Uri.decode(it) }

        return uri.fragmentParam("access_token")
    }

    private fun Uri.queryParam(key: String): String? =
        getQueryParameter(key)

    private fun Uri.fragmentParam(key: String): String? {
        val frag = fragment ?: return null
        frag.split("&").forEach { pair ->
            val idx = pair.indexOf("=")
            if (idx <= 0) return@forEach
            val k = pair.substring(0, idx)
            val v = pair.substring(idx + 1)
            if (k == key && v.isNotBlank()) return Uri.decode(v)
        }
        return null
    }
}