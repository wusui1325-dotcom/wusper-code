package com.wusper.code.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.wusper.code.data.i18n.AppStrings
import com.wusper.code.data.model.AgentBlock
import com.wusper.code.data.model.BlockStatus

private class WusperAskJsBridge(
    private val onSubmit: (String) -> Unit
) {
    @JavascriptInterface
    fun submit(payload: String) {
        onSubmit(payload)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AskWebViewCard(
    block: AgentBlock,
    strings: AppStrings,
    onSubmitResponse: (String) -> Unit
) {
    var fallbackReply by remember { mutableStateOf("") }
    val isAnswered = block.status == BlockStatus.COMPLETED && !block.userResponse.isNullOrBlank()
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f

    val wrappedHtml = remember(block.content, isDark) {
        val bg = if (isDark) "#18181C" else "#F3F3F6"
        val fg = if (isDark) "#FAFAFA" else "#0E0E10"
        val btnBg = if (isDark) "#FFFFFF" else "#0E0E10"
        val btnFg = if (isDark) "#0E0E10" else "#FFFFFF"
        val inputBg = if (isDark) "#27272A" else "#FFFFFF"
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
            body { margin: 0; padding: 12px; background: $bg; color: $fg; font-size: 14px; line-height: 1.5; }
            button { background: $btnBg; color: $btnFg; border: none; border-radius: 10px; padding: 8px 14px; font-weight: 600; cursor: pointer; margin: 4px 4px 4px 0; }
            input, select, textarea { background: $inputBg; color: $fg; border: none; border-radius: 10px; padding: 8px 10px; width: 100%; margin: 6px 0; }
          </style>
        </head>
        <body>
          ${block.content}
        </body>
        </html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isAnswered) Icons.Rounded.CheckCircle else Icons.Rounded.QuestionAnswer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.askPrompt,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(8.dp))

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    addJavascriptInterface(
                        WusperAskJsBridge { payload ->
                            post { onSubmitResponse(payload) }
                        },
                        "WusperBridge"
                    )
                    loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                if (webView.tag != wrappedHtml) {
                    webView.tag = wrappedHtml
                    webView.loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp, max = 360.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        if (isAnswered) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "↳ ${block.userResponse}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BasicTextField(
                    value = fallbackReply,
                    onValueChange = { fallbackReply = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (fallbackReply.isEmpty()) {
                            Text(
                                text = strings.askFallbackPlaceholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(enabled = fallbackReply.isNotBlank()) {
                            onSubmitResponse(fallbackReply.trim())
                            fallbackReply = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = strings.send,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
