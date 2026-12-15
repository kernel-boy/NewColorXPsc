package com.oneplus.newcolorxpsc.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.oneplus.coloros17.ui.components.SettingsGroup
import com.oneplus.newcolorxpsc.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private data class IconChoice(val id: String, val label: String, val preview: String, val packageName: String)

private val baseIcon = IconChoice("base", "Основная", "", "NewColorXPsc.apk")

private val iconChoices = listOf(
    IconChoice("space", "Космос", "icon-space.png", "NewColorXPsc-space.apk"),
    IconChoice("insight", "Идея", "icon-insight.png", "NewColorXPsc-insight.apk"),
    IconChoice("green", "Куб", "icon-green.png", "NewColorXPsc-green.apk"),
)

/** Show the icon strip only after every remote preview is downloaded and verified. */
@Composable
internal fun ProjectIconPicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var icons by remember { mutableStateOf<Map<String, Bitmap>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pendingChoice by remember { mutableStateOf<IconChoice?>(null) }
    val installAllowed = remember { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        installAllowed.value = context.packageManager.canRequestPackageInstalls()
        if (!installAllowed.value) pendingChoice = null
    }

    fun downloadAndInstall(choice: IconChoice) {
        scope.launch {
            busy = true
            val apk = withContext(Dispatchers.IO) {
                runCatching { downloadVariant(choice, context.applicationContext) }.getOrNull()
            }
            busy = false
            if (apk == null) {
                Toast.makeText(context, "Не удалось загрузить или проверить APK", Toast.LENGTH_LONG).show()
            } else {
                runCatching { installVariant(context, apk) }
                    .onFailure { Toast.makeText(context, "Не удалось открыть установщик", Toast.LENGTH_LONG).show() }
            }
        }
    }

    fun requestIconChange(choice: IconChoice) {
        if (busy) return
        if (!context.packageManager.canRequestPackageInstalls()) {
            pendingChoice = choice
            permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:${context.packageName}")))
            return
        }
        downloadAndInstall(choice)
    }

    LaunchedEffect(installAllowed.value) {
        val choice = pendingChoice
        if (installAllowed.value && choice != null) {
            pendingChoice = null
            downloadAndInstall(choice)
        }
    }

    LaunchedEffect(context) {
        icons = withContext(Dispatchers.IO) {
            runCatching { iconChoices.associate { it.id to downloadPreview(it) } }.getOrNull()
        }
    }

    val loadedIcons = icons ?: return
    SettingsGroup(cornerRadius = 20.dp, bottomPadding = 12.dp) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Иконка приложения", modifier = Modifier.align(Alignment.CenterHorizontally))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    IconChoiceItem(
                        label = "Основная",
                        bitmap = remember(context) {
                            context.packageManager.getApplicationIcon(context.packageName)
                                .toBitmap(128, 128)
                        },
                        selected = BuildConfig.LAUNCHER_ICON == "base",
                        enabled = !busy && BuildConfig.LAUNCHER_ICON != "base",
                    ) { requestIconChange(baseIcon) }
                }
                items(iconChoices, key = { it.id }) { choice ->
                    IconChoiceItem(
                        label = choice.label,
                        bitmap = loadedIcons.getValue(choice.id),
                        selected = BuildConfig.LAUNCHER_ICON == choice.id,
                        enabled = !busy && BuildConfig.LAUNCHER_ICON != choice.id,
                    ) { requestIconChange(choice) }
                }
            }
            if (busy) Text("Загрузка приложения…", modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun IconChoiceItem(
    label: String,
    bitmap: Bitmap,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = if (enabled) Modifier.clickable(onClick = onClick) else Modifier,
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = label,
            modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp))
                .then(if (selected) Modifier.border(2.dp, androidx.compose.ui.graphics.Color(0xFF247CFF), RoundedCornerShape(16.dp)) else Modifier),
        )
        Text(label)
    }
}

private suspend fun downloadPreview(choice: IconChoice): Bitmap {
    val bytes = downloadBytes("${choice.preview}", 1_000_000)
    val expected = when (choice.id) {
        "space" -> "91c5a501963ec763b19a2f8971d844e94f37f57e9fc57e8a4172e07b1218ca3e"
        "insight" -> "6839f241bc4d7e248e32ad50af9b1ebefc135f9190033051a46586884e2ee56d"
        else -> "10e132c05e6b00b9222fd6ae7e4adc6a52e7d4070bd61381bf6b6be42258d9af"
    }
    require(sha256(bytes) == expected)
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        .also { require(it.width in 1..1024 && it.height in 1..1024) }
}

private suspend fun downloadVariant(choice: IconChoice, context: Context): File {
    val bytes = downloadBytes(choice.packageName, 8_000_000)
    val expected = releaseChecksum(choice.packageName)
    require(sha256(bytes) == expected) { "APK checksum mismatch" }
    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val file = File(dir, "icon-${choice.id}.apk").apply { writeBytes(bytes) }
    val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
    val candidate = requireNotNull(context.packageManager.getPackageArchiveInfo(file.absolutePath, flags))
    require(candidate.packageName == BuildConfig.APPLICATION_ID)
    require(candidate.longVersionCode == BuildConfig.VERSION_CODE.toLong())
    require(candidate.applicationInfo?.loadIcon(context.packageManager) != null)
    val installed = context.packageManager.getPackageInfo(BuildConfig.APPLICATION_ID, flags)
    require(candidate.signingInfo?.apkContentsSigners?.toSet() == installed.signingInfo?.apkContentsSigners?.toSet())
    return file
}

private suspend fun releaseChecksum(assetName: String): String {
    val manifest = downloadBytes("SHA256SUMS.txt", 16_000)
        .toString(Charsets.UTF_8)
    val line = manifest.lineSequence().firstOrNull { it.trim().endsWith("  $assetName") }
        ?: error("APK checksum not found in release manifest")
    return line.trim().substringBefore(' ').also { require(it.matches(Regex("[a-fA-F0-9]{64}"))) }
}

private fun installVariant(context: Context, apk: File) {
    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
    context.startActivity(Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    })
}

private suspend fun downloadBytes(name: String, limit: Int): ByteArray = withContext(Dispatchers.IO) {
    val connection = URL("https://github.com/kernel-boy/NewColorXPsc/releases/latest/download/$name")
        .openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8000
        connection.readTimeout = 20000
        connection.setRequestProperty("Accept-Encoding", "identity")
        require(connection.responseCode == HttpURLConnection.HTTP_OK)
        require(connection.contentLengthLong in 1..limit.toLong())
        connection.inputStream.use { input -> input.readNBytes(limit + 1).also { require(it.size in 1..limit) } }
    } finally {
        connection.disconnect()
    }
}

private fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
