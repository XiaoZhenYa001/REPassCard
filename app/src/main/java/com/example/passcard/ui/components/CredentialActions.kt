package com.example.passcard.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.net.URI
import java.net.URISyntaxException

@Composable
internal fun OnCredentialSurfacePaused(onPause: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestOnPause by rememberUpdatedState(onPause)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) latestOnPause()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

internal fun passwordWebsiteUri(website: String): URI? {
    val value = website.trim()
    val candidate = when {
        value.startsWith("https://", ignoreCase = true) -> "https://" + value.substring(8)
        value.startsWith("http://", ignoreCase = true) -> "http://" + value.substring(7)
        "://" in value || value.isBlank() -> return null
        else -> "https://$value"
    }
    val uri = try {
        URI(candidate)
    } catch (_: URISyntaxException) {
        return null
    }
    return uri.takeIf { it.host != null && it.rawUserInfo == null && it.port in -1..65535 }
}

@Composable
internal fun PasswordWebsiteButton(website: URI, isChinese: Boolean, enabled: Boolean = true) {
    val context = LocalContext.current
    val error = if (isChinese) "无法打开网站" else "Could not open website"
    TextButton(
        enabled = enabled,
        onClick = {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(website.toASCIIString()))
                        .addCategory(Intent.CATEGORY_BROWSABLE)
                )
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            } catch (_: SecurityException) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            }
        }
    ) {
        Text(if (isChinese) "打开网站" else "Open website")
    }
}
