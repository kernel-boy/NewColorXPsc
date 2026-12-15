package com.oneplus.newcolorxpsc.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oneplus.newcolorxpsc.BuildConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class Stage { IDLE, RUNNING, PAUSED, VERIFYING, READY, FAILED, INVALID }
internal data class Transfer(val stage: Stage = Stage.IDLE, val bytes: Long = 0)

// Serialize writes even if the screen is reopened while a cancelled network read is unwinding.
private val apkLock = Mutex()

internal class UpdateDownload(app: Application) : AndroidViewModel(app) {
    private val dir = File(app.cacheDir, "updates")
    private val state = MutableStateFlow(Transfer())
    val transfer = state.asStateFlow()
    private var job: Job? = null
    var selected: ReleaseResult? = null
        private set

    private fun target(release: ReleaseResult) = File(dir, "${release.number}-${release.digest}.apk")

    @Synchronized
    fun select(release: ReleaseResult) {
        if (selected == release) return
        job?.cancel()
        selected = release
        state.value = Transfer()
        if (release.state == Check.AVAILABLE) runTransfer(release, restoreOnly = true)
        else if (release.state == Check.CURRENT) {
            job = viewModelScope.launch(Dispatchers.IO) {
                apkLock.withLock { dir.listFiles()?.forEach { it.delete() } }
            }
        }
    }

    @Synchronized
    fun start(release: ReleaseResult) {
        if (release.state != Check.AVAILABLE) return
        selected = release
        job?.cancel()
        state.value = Transfer(Stage.RUNNING, state.value.bytes)
        runTransfer(release, restoreOnly = false)
    }

    @Synchronized
    fun pause() {
        if (state.value.stage != Stage.RUNNING) return
        job?.cancel()
        state.value = state.value.copy(stage = Stage.PAUSED)
    }

    private fun runTransfer(release: ReleaseResult, restoreOnly: Boolean) {
        val file = target(release)
        job = viewModelScope.launch(Dispatchers.IO) {
            // Cancellation and progress publication must not race with Pause or a new selection.
            fun publish(next: Transfer) = synchronized(this@UpdateDownload) {
                ensureActive()
                state.value = next
            }
            apkLock.withLock {
                try {
                    dir.mkdirs()
                    dir.listFiles()?.filter { it != file }?.forEach { it.delete() }
                    if (file.length() > release.bytes) file.delete()
                    ensureActive()
                    if (file.length() < release.bytes) {
                        if (restoreOnly) {
                            publish(if (file.length() > 0) Transfer(Stage.PAUSED, file.length()) else Transfer())
                            return@withLock
                        }
                        downloadApk(release, file) {
                            ensureActive()
                            publish(Transfer(Stage.RUNNING, it))
                        }
                    }
                    ensureActive()
                    publish(Transfer(Stage.VERIFYING, file.length()))
                    if (!verified(file, release)) throw InvalidPackage()
                    ensureActive()
                    publish(Transfer(Stage.READY, file.length()))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: InvalidPackage) {
                    ensureActive()
                    file.delete()
                    publish(Transfer(Stage.INVALID))
                } catch (_: Exception) {
                    ensureActive()
                    publish(Transfer(Stage.FAILED, file.length()))
                }
            }
        }
    }

    private fun verified(file: File, release: ReleaseResult): Boolean {
        if (file.length() != release.bytes || !matchesDigest(file, release.digest)) return false
        val pm = getApplication<Application>().packageManager
        val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        val apk = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: return false
        if (apk.packageName != BuildConfig.APPLICATION_ID ||
            apk.longVersionCode != release.number.toLong() || release.number <= BuildConfig.VERSION_CODE
        ) return false
        val installed = pm.getPackageInfo(BuildConfig.APPLICATION_ID, flags)
        val current = installed.signingInfo?.apkContentsSigners?.toSet().orEmpty()
        return current.isNotEmpty() && current == apk.signingInfo?.apkContentsSigners?.toSet()
    }

    fun install(context: Context, release: ReleaseResult) {
        if (selected != release || state.value.stage != Stage.READY) return
        val file = target(release)
        if (file.length() != release.bytes) {
            state.value = Transfer(Stage.FAILED)
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        context.startActivity(Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }
}
