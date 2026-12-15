package com.oneplus.newcolorxpsc.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.R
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
internal fun UpdatePanel(
    strings: AppStrings,
    primary: Color,
    secondary: Color,
    glass: WallpaperGlassStyle,
) {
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
    Text(title, color = primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    Spacer(Modifier.height(4.dp))
    Text("NewColorXPsc " + RootAndLspHelper.appVersionLabel, color = secondary, fontSize = 13.sp)
    val available = result.state == Check.AVAILABLE
    if (available) {
        val size = android.text.format.Formatter.formatShortFileSize(context, result.bytes)
        Text(listOf(result.version, size).filter { it.isNotBlank() }.joinToString(" · "), color = primary)
    }
    Spacer(Modifier.height(20.dp))
    if (result.state != Check.LOADING) {
        UpdateAction(
            label = if (available) strings.softwareUpdateDownloadPackage
                else lStr("Проверить ещё раз", "Check again", "Ҡабат тикшерергә", "重新检查"),
            icon = {
                Icon(
                    if (available) Icons.Rounded.Download else Icons.Rounded.Refresh,
                    contentDescription = null, modifier = Modifier.size(21.dp), tint = Color.White,
                )
            },
            onClick = {
                if (available) {
                    context.openProjectLink("$RELEASES/download/build-${result.number}/NewColorXPsc.apk")
                } else {
                    result = ReleaseResult(Check.LOADING)
                    refresh++
                }
            },
        )
    } else {
        Spacer(Modifier.height(52.dp))
    }
    Spacer(Modifier.height(10.dp))
    UpdateAction(
        label = lStr("Доступ к GitHub", "GitHub access", "GitHub рөхсәте", "GitHub 访问权限"),
        glass = glass,
        icon = {
            Icon(painterResource(R.drawable.ic_github), contentDescription = null,
                modifier = Modifier.size(20.dp), tint = Color.White)
        },
        onClick = { edit = true },
    )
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

@Composable
private fun UpdateAction(
    label: String,
    glass: WallpaperGlassStyle? = null,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val haptic = rememberHapticClick()
    val fill = if (glass == null) {
        Modifier.background(ColorOS17Theme.tokens.primary)
    } else {
        Modifier.background(glass.fillBrush)
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, glass.borderBrush, CircleShape)
    }
    Row(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .then(fill)
            .clickable(role = Role.Button) {
                haptic()
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp,
            textAlign = TextAlign.Center, style = androidx.compose.ui.text.TextStyle.Default)
    }
}
