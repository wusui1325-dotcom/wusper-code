package com.wusper.code.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun ScrollableAskWebView(
    wrappedHtml: String,
    onSubmitResponse: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                isVerticalScrollBarEnabled = true
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_IF_CONTENT_SCROLLS

                // Prevent parent LazyColumn from stealing vertical scroll gestures inside the <ask> card!
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }

                addJavascriptInterface(
                    WusperAskJsBridge { payload ->
                        post { onSubmitResponse(payload) }
                    },
                    "WusperBridge"
                )
                tag = wrappedHtml
                loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != wrappedHtml) {
                webView.tag = wrappedHtml
                webView.loadDataWithBaseURL(null, wrappedHtml, "text/html", "UTF-8", null)
            }
        },
        modifier = modifier
    )
}

@Composable
fun AskWebViewCard(
    block: AgentBlock,
    strings: AppStrings,
    onSubmitResponse: (String) -> Unit
) {
    var fallbackReply by remember { mutableStateOf("") }
    var isFullscreen by remember { mutableStateOf(false) }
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
            html, body { margin: 0; padding: 0; background: $bg; color: $fg; overflow-y: auto; -webkit-overflow-scrolling: touch; }
            body { padding: 14px; font-size: 14px; line-height: 1.55; }
            button { background: $btnBg; color: $btnFg; border: none; border-radius: 10px; padding: 9px 15px; font-weight: 600; cursor: pointer; margin: 4px 4px 4px 0; }
            input, select, textarea { background: $inputBg; color: $fg; border: none; border-radius: 10px; padding: 9px 11px; width: 100%; margin: 6px 0; }
          </style>
        </head>
        <body>
          ${block.content}
        </body>
        </html>
        """.trimIndent()
    }

    val handleSubmit: (String) -> Unit = { payload ->
        isFullscreen = false
        onSubmitResponse(payload)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        // Card Header with Top-Right Fullscreen Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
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
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { isFullscreen = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = "Fullscreen",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (!isFullscreen) {
            ScrollableAskWebView(
                wrappedHtml = wrappedHtml,
                onSubmitResponse = handleSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        if (isAnswered) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "↳ ${block.userResponse}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(8.dp))
            FallbackAskReplyBar(
                value = fallbackReply,
                onValueChange = { fallbackReply = it },
                strings = strings,
                onSend = {
                    handleSubmit(fallbackReply.trim())
                    fallbackReply = ""
                }
            )
        }
    }

    // Fullscreen <ask> Dialog
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Icon(
                        imageVector = if (isAnswered) Icons.Rounded.CheckCircle else Icons.Rounded.QuestionAnswer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.askPrompt,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { isFullscreen = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = "Exit Fullscreen",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                ScrollableAskWebView(
                    wrappedHtml = wrappedHtml,
                    onSubmitResponse = handleSubmit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                )

                if (isAnswered) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "↳ ${block.userResponse}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                    FallbackAskReplyBar(
                        value = fallbackReply,
                        onValueChange = { fallbackReply = it },
                        strings = strings,
                        onSend = {
                            handleSubmit(fallbackReply.trim())
                            fallbackReply = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FallbackAskReplyBar(
    value: String,
    onValueChange: (String) -> Unit,
    strings: AppStrings,
    onSend: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (value.isEmpty()) {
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
                .clickable(enabled = value.isNotBlank(), onClick = onSend),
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
