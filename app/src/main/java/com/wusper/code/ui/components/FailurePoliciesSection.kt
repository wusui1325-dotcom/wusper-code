package com.wusper.code.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wusper.code.data.model.AppLanguage
import com.wusper.code.data.model.AppSettings
import com.wusper.code.data.model.FailureAction

fun failureActionLabel(lang: AppLanguage, action: FailureAction): String = when (lang) {
    AppLanguage.ZH_TW -> when (action) {
        FailureAction.TRY_FIX -> "嘗試解決"
        FailureAction.STOP -> "停止"
        FailureAction.ASK -> "詢問"
    }
    AppLanguage.ZH_CN -> when (action) {
        FailureAction.TRY_FIX -> "尝试解决"
        FailureAction.STOP -> "停止"
        FailureAction.ASK -> "询问"
    }
    AppLanguage.EN -> when (action) {
        FailureAction.TRY_FIX -> "Try Fix"
        FailureAction.STOP -> "Stop"
        FailureAction.ASK -> "Ask"
    }
}

fun openAllFilesAccessSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val intent = runCatching {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        }.getOrElse {
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

@Composable
fun FailurePoliciesEditor(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    val lang = settings.language
    val rows = listOf(
        Triple(
            Icons.Rounded.BuildCircle,
            when (lang) {
                AppLanguage.ZH_TW -> "沒有對應執行環境（如缺 Python / Git）"
                AppLanguage.ZH_CN -> "没有对应执行环境（如缺 Python / Git）"
                AppLanguage.EN -> "Missing execution runtime (e.g. Python / Git)"
            },
            settings.onMissingRuntime to { a: FailureAction -> onUpdate { it.copy(onMissingRuntime = a) } }
        ),
        Triple(
            Icons.Rounded.GppBad,
            when (lang) {
                AppLanguage.ZH_TW -> "權限不足或目錄無權存取"
                AppLanguage.ZH_CN -> "权限不足或目录无权访问"
                AppLanguage.EN -> "Permission denied / directory inaccessible"
            },
            settings.onPermissionDenied to { a: FailureAction -> onUpdate { it.copy(onPermissionDenied = a) } }
        ),
        Triple(
            Icons.Rounded.WifiOff,
            when (lang) {
                AppLanguage.ZH_TW -> "網路連線失敗或 API 逾時"
                AppLanguage.ZH_CN -> "网络连接失败或 API 超时"
                AppLanguage.EN -> "Network error or API timeout"
            },
            settings.onNetworkError to { a: FailureAction -> onUpdate { it.copy(onNetworkError = a) } }
        ),
        Triple(
            Icons.Rounded.ErrorOutline,
            when (lang) {
                AppLanguage.ZH_TW -> "Shell 指令執行失敗或測試未通過"
                AppLanguage.ZH_CN -> "Shell 命令执行失败或测试未通过"
                AppLanguage.EN -> "Command failed or tests returned non-zero"
            },
            settings.onCommandFailed to { a: FailureAction -> onUpdate { it.copy(onCommandFailed = a) } }
        ),
        Triple(
            Icons.Rounded.HelpOutline,
            when (lang) {
                AppLanguage.ZH_TW -> "需求模糊或存在破壞性風險"
                AppLanguage.ZH_CN -> "需求模糊或存在破坏性风险"
                AppLanguage.EN -> "Ambiguous requirement or destructive risk"
            },
            settings.onAmbiguousOrRisky to { a: FailureAction -> onUpdate { it.copy(onAmbiguousOrRisky = a) } }
        ),
        Triple(
            Icons.Rounded.Speed,
            when (lang) {
                AppLanguage.ZH_TW -> "接近步驟上限或上下文快滿時"
                AppLanguage.ZH_CN -> "接近步骤上限或上下文快满时"
                AppLanguage.EN -> "Approaching step or context limit"
            },
            settings.onStepLimitApproaching to { a: FailureAction -> onUpdate { it.copy(onStepLimitApproaching = a) } }
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { (icon, title, statePair) ->
            val (current, setter) = statePair
            FailurePolicyRow(
                icon = icon,
                title = title,
                lang = lang,
                current = current,
                onSelect = setter
            )
        }
    }
}

@Composable
private fun FailurePolicyRow(
    icon: ImageVector,
    title: String,
    lang: AppLanguage,
    current: FailureAction,
    onSelect: (FailureAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FailureAction.entries.forEach { action ->
                val active = action == current
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .clickable { onSelect(action) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = failureActionLabel(lang, action),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
