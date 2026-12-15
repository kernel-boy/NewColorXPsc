package com.oneplus.newcolorxpsc.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.oneplus.coloros17.ui.bottombar.ColorOsTopBarButton
import com.oneplus.coloros17.ui.components.rememberHapticClick
import com.oneplus.coloros17.ui.theme.ColorOS17Theme
import com.oneplus.newcolorxpsc.BuildConfig
import com.oneplus.newcolorxpsc.R
import com.oneplus.newcolorxpsc.system.RootAndLspHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun UpdatePanel(
    strings: AppStrings,
    download: UpdateDownload,
    primary: Color,
    secondary: Color,
    glass: WallpaperGlassStyle,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val access = remember(context) { ReleaseAccess(context) }
    var result by remember { mutableStateOf(download.selected ?: ReleaseResult(Check.LOADING)) }
    var edit by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(owner, refresh) {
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
                if (download.transfer.value.stage == Stage.IDLE) result = ReleaseResult(Check.ACCESS)
                return@repeatOnLifecycle
            }
            while (true) {
                if (download.transfer.value.stage == Stage.IDLE) {
                    val latest = withContext(Dispatchers.IO) {
                        runCatching {
                            val checked = checkRelease(token, BuildConfig.VERSION_CODE)
                            if (checked.state == Check.ACCESS && token.isNotEmpty()) {
                                checkRelease("", BuildConfig.VERSION_CODE)
                            } else checked
                        }.getOrDefault(ReleaseResult(Check.ERROR))
                    }
                    if (download.transfer.value.stage == Stage.IDLE) {
                        download.select(latest)
                        result = latest
                    }
                }
                delay(if (token.isEmpty()) 120_000L else 60_000L)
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
    when {
        available -> PackageControls(result, download, strings, glass)
        result.state == Check.LOADING -> Spacer(Modifier.height(52.dp))
        else -> UpdateAction(
            label = lStr("Проверить ещё раз", "Check again", "Ҡабат тикшерергә", "重新检查"),
            icon = { Icon(Icons.Rounded.Refresh, null, Modifier.size(21.dp), tint = Color.White) },
            onClick = {
                result = ReleaseResult(Check.LOADING)
                refresh++
            },
        )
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
                        "Обновления доступны без входа. Токен только для чтения нужен лишь для повышения лимита запросов.",
                        "Updates work without signing in. A read-only token is optional for higher request limits.",
                        "Яңыртыу өсөн инеү кәрәкмәй. Токен һорауҙар лимитын арттыра.",
                        "无需登录即可更新。只读令牌可提高请求限额。"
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
    val largeText = LocalDensity.current.fontScale >= 1.3f
    val fill = if (glass == null) {
        Modifier.background(ColorOS17Theme.tokens.primary)
    } else {
        Modifier.background(glass.fillBrush)
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, glass.borderBrush, CircleShape)
    }
    ColorOsTopBarButton(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().height(if (largeText) 88.dp else 52.dp),
        onClick = { haptic(); onClick() },
        background = { Box(Modifier.fillMaxSize().clip(CircleShape).then(fill)) },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Text(label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp,
                maxLines = if (largeText) 2 else 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle.Default)
        }
    }
}

@Composable
private fun PackageControls(
    release: ReleaseResult,
    download: UpdateDownload,
    strings: AppStrings,
    glass: WallpaperGlassStyle,
) {
    val context = LocalContext.current
    val transfer by download.transfer.collectAsState()
    val error = lStr("Не удалось открыть установщик", "Installer unavailable", "Урнаштырыусы асылманы", "无法打开安装程序")
    val permission = lStr("Разрешите установку из NewColorXPsc", "Allow installs from NewColorXPsc",
        "NewColorXPsc аша ҡуйырға рөхсәт итегеҙ", "请允许 NewColorXPsc 安装应用")
    fun install() {
        runCatching { download.install(context, release) }
            .onFailure { Toast.makeText(context, error, Toast.LENGTH_LONG).show() }
    }
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (context.packageManager.canRequestPackageInstalls()) install()
        else Toast.makeText(context, permission, Toast.LENGTH_LONG).show()
    }
    when (transfer.stage) {
        Stage.READY -> UpdateAction(
            label = lStr("Обновить", "Update", "Яңыртырға", "更新"),
            icon = { Icon(Icons.Rounded.SystemUpdate, null, Modifier.size(21.dp), tint = Color.White) },
            onClick = {
                if (context.packageManager.canRequestPackageInstalls()) install()
                else runCatching {
                    settings.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        "package:${context.packageName}".toUri()))
                }.onFailure { Toast.makeText(context, permission, Toast.LENGTH_LONG).show() }
            },
        )
        Stage.IDLE, Stage.INVALID -> {
            if (transfer.stage == Stage.INVALID) {
                Text(lStr("Проверка APK не пройдена", "APK verification failed", "APK тикшереү үтмәне", "安装包校验失败"),
                    color = Color.White, fontSize = 13.sp)
            }
            UpdateAction(
                label = strings.softwareUpdateDownloadPackage,
                icon = { Icon(Icons.Rounded.Download, null, Modifier.size(21.dp), tint = Color.White) },
                onClick = { download.start(release) },
            )
        }
        else -> {
            val running = transfer.stage == Stage.RUNNING
            val verifying = transfer.stage == Stage.VERIFYING
            val fraction = (transfer.bytes.toFloat() / release.bytes).coerceIn(0f, 1f)
            val label = when (transfer.stage) {
                Stage.VERIFYING -> lStr("Проверяем APK…", "Verifying APK…", "APK тикшерелә…", "正在校验…")
                Stage.PAUSED -> lStr("Пауза", "Paused", "Туҡтатылды", "已暂停")
                Stage.FAILED -> lStr("Ошибка загрузки", "Download failed", "Йөкләү хатаһы", "下载失败")
                else -> lStr("Загрузка", "Downloading", "Йөкләү", "下载中")
            }
            val haptic = rememberHapticClick()
            Row(
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 56.dp)
                    .clip(CircleShape).background(glass.fillBrush).background(Color.Black.copy(alpha = .38f))
                    .border(1.dp, glass.borderBrush, CircleShape).padding(start = 20.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, Modifier.weight(1f), color = Color.White, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${(fraction * 100).toInt()}%", color = Color.White, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth().height(5.dp).progressSemantics(fraction)
                        .clip(CircleShape).background(Color.White.copy(alpha = .24f))) {
                        Box(Modifier.fillMaxWidth(fraction).height(5.dp)
                            .background(ColorOS17Theme.tokens.primary, CircleShape))
                    }
                }
                if (!verifying) {
                    ColorOsTopBarButton(
                        modifier = Modifier.size(46.dp),
                        background = { Box(Modifier.fillMaxSize().background(ColorOS17Theme.tokens.primary, CircleShape)) },
                        onClick = {
                            haptic()
                            if (running) download.pause() else download.start(release)
                        },
                    ) {
                        Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (running) lStr("Приостановить", "Pause", "Туҡтатырға", "暂停")
                            else lStr("Продолжить", "Resume", "Дауам итергә", "继续"),
                            tint = Color.White)
                    }
                }
            }
        }
    }
}
