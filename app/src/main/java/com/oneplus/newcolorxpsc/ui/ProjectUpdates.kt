package com.oneplus.newcolorxpsc.ui

import android.content.Context
import android.content.Intent
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.widget.Toast
import androidx.core.net.toUri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

internal const val PROJECT_REPO = "kernel-boy/NewColorXPsc"
internal const val RELEASES = "https://github.com/$PROJECT_REPO/releases"

internal fun Context.openProjectLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: android.content.ActivityNotFoundException) {
        Toast.makeText(this, url, Toast.LENGTH_LONG).show()
    }
}

// Store only ciphertext outside backups. The key stays in Android Keystore.
internal class ReleaseAccess(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "release-access"))
    private val alias = "github-release-access"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(alias, null) as? SecretKey ?: KeyGenerator
            .getInstance("AES", "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            }.generateKey()
    }

    fun read(): String {
        if (!file.baseFile.exists()) return ""
        val bytes = file.readFully()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOf(12)))
        return cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString()
    }

    fun save(token: String) {
        if (token.isEmpty()) return file.delete()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val data = cipher.iv + cipher.doFinal(token.encodeToByteArray())
        val out = file.startWrite()
        try {
            out.write(data)
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }
}

internal enum class Check { LOADING, ACCESS, EMPTY, CURRENT, AVAILABLE, ERROR }
internal data class ReleaseResult(
    val state: Check,
    val number: Int = 0,
    val bytes: Long = 0,
    val version: String = "",
    val digest: String = "",
)

internal fun releaseVersion(title: String): String =
    Regex("""^NewColorXPsc (\d+\.\d+\.\d+)(?: |$)""").find(title)?.groupValues?.get(1).orEmpty()

internal fun compareBuild(tag: String, hasApk: Boolean, installed: Int): ReleaseResult {
    val number = tag.removePrefix("build-").toIntOrNull()
    if (number == null || tag != "build-$number" || number <= 0 || !hasApk) {
        return ReleaseResult(Check.ERROR)
    }
    return ReleaseResult(if (number > installed) Check.AVAILABLE else Check.CURRENT, number)
}

internal fun checkRelease(token: String, installed: Int): ReleaseResult {
    val connection = URL("https://api.github.com/repos/$PROJECT_REPO/releases/latest")
        .openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 6000
        connection.readTimeout = 8000
        connection.useCaches = false
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        if (token.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $token")
        when (connection.responseCode) {
            200 -> Unit
            401, 403 -> return ReleaseResult(Check.ACCESS)
            404 -> return ReleaseResult(if (token.isEmpty()) Check.ACCESS else Check.EMPTY)
            else -> return ReleaseResult(Check.ERROR)
        }
        val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length()).firstNotNullOfOrNull {
            val asset = assets.getJSONObject(it)
            asset.takeIf { it.getString("name") == "NewColorXPsc.apk" }
        } ?: return ReleaseResult(Check.ERROR)
        val digest = apk.optString("digest").removePrefix("sha256:")
        val bytes = apk.getLong("size")
        if (!validAsset(bytes, digest)) return ReleaseResult(Check.ERROR)
        return compareBuild(release.getString("tag_name"), true, installed)
            .copy(bytes = bytes, version = releaseVersion(release.optString("name")), digest = digest)
    } finally {
        connection.disconnect()
    }
}
