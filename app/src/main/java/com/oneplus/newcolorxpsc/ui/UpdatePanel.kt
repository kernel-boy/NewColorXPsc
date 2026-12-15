package com.oneplus.newcolorxpsc.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.oneplus.newcolorxpsc.BuildConfig
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun UpdatePanel(strings: AppStrings, primary: Color, secondary: Color) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val access = remember(context) { ReleaseAccess(context) }
    var result by remember { mutableStateOf(ReleaseResult(Check.LOADING)) }
    var edit by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(owner, refresh) {
        result = ReleaseResult(Check.LOADING)
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val replacement = pending
            val token = withContext(Dispatchers.IO) {
                runCatching {
                    if (replacement != null) access.save(replacement)
                    access.read()
                }.getOrNull()
            }
            pending = null
            if (token == null) {
                result = ReleaseResult(Check.ACCESS)
                return@repeatOnLifecycle
            }
            while (true) {
                result = withContext(Dispatchers.IO) {
                    runCatching { checkRelease(token, BuildConfig.VERSION_CODE) }
                        .getOrDefault(ReleaseResult(Check.ERROR))
                }
                if (result.state == Check.ACCESS || token.isEmpty()) break
                delay(60_000)
            }
        }
    }

    val title = when (result.state) {
        Check.LOADING -> lStr("Проверяем обновления…", "Checking for updates…", "Яңыртыуҙар тикшерелә…", "正在检查更新…")
        Check.ACCESS -> lStr("Нужен доступ к GitHub", "GitHub access required", "GitHub рөхсәте кәрәк", "需要 GitHub 访问权限")
        Check.EMPTY -> lStr("Нет сборок или нет доступа", "No builds or no access", "Йыйынтыҡ йәки рөхсәт юҡ", "暂无版本或无权访问")
        Check.CURRENT -> strings.softwareUpdateUpToDate
        Check.AVAILABLE -> lStr("Доступна сборка", "Build available", "Яңы йыйылма", "可用版本") + " #${result.number}"
        Check.ERROR -> lStr("Не удалось проверить обновления", "Update check failed", "Тикшереү хатаһы", "检查更新失败")
    }
    Text(title, color = primary, textAlign = TextAlign.Center)
    Text("NewColorXPsc " + RootAndLspHelper.appVersionLabel, color = secondary)
    if (result.state == Check.AVAILABLE) {
        val size = android.text.format.Formatter.formatShortFileSize(context, result.bytes)
        Text(listOf(result.version, size).filter { it.isNotBlank() }.joinToString(" · "), color = primary)
        Button(onClick = {
            context.openProjectLink("$RELEASES/download/build-${result.number}/NewColorXPsc.apk")
        }) { Text(strings.softwareUpdateDownloadPackage) }
    } else if (result.state != Check.LOADING) {
        Button(onClick = { result = ReleaseResult(Check.LOADING); refresh++ }) {
            Text(lStr("Проверить ещё раз", "Check again", "Ҡабат тикшерергә", "重新检查"))
        }
    }
    TextButton(onClick = { edit = true }) {
        Text(lStr("Доступ к GitHub", "GitHub access", "GitHub рөхсәте", "GitHub 访问权限"), color = primary)
    }
    TextButton(onClick = { context.openProjectLink(RELEASES) }) {
        Text("GitHub Releases ↗", color = secondary)
    }
    if (edit) {
        var input by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { edit = false },
            title = { Text("GitHub · $PROJECT_REPO") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text(lStr(
                        "Для проверки нужен fine-grained token только для этого репозитория с правом Contents: Read-only. Для скачивания войдите в GitHub в браузере.",
                        "Use a fine-grained token limited to this repository with Contents: Read-only. Sign in to GitHub in your browser to download.",
                        "Был репозиторий өсөн генә Contents: Read-only хоҡуҡлы fine-grained token кәрәк. Йөкләү өсөн браузерҙа GitHub-ҡа инегеҙ.",
                        "使用仅限此仓库、具有 Contents: Read-only 权限的细粒度令牌。下载时请在浏览器中登录 GitHub。"
                    ))
                    OutlinedTextField(input, { input = it.trim() }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), label = { Text("github_pat_…") })
                    TextButton(onClick = { context.openProjectLink("https://github.com/settings/personal-access-tokens/new") }) {
                        Text(lStr("Создать токен", "Create token", "Токен булдырырға", "创建令牌"))
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = input.startsWith("github_pat_"), onClick = {
                    pending = input
                    edit = false
                    refresh++
                }) { Text(lStr("Сохранить", "Save", "Һаҡларға", "保存")) }
            },
            dismissButton = {
                TextButton(onClick = { pending = ""; edit = false; refresh++ }) {
                    Text(lStr("Удалить токен", "Remove token", "Токенды юйырға", "删除令牌"))
                }
            },
        )
    }
}
