package com.autrix.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.autrix.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val QUIET_CHECK_EVERY_MS = 6 * 60 * 60 * 1000L
private const val ACTION_INSTALL_STATUS = "com.autrix.update.INSTALL_STATUS"

/**
 * Updates AUTRIX from its public GitHub release page. Nothing is installed silently: the driver
 * taps "Download and install", AUTRIX checks the file against GitHub's SHA-256 digest, and Android's
 * own installer asks for confirmation. Android also refuses any file not signed with the same key as
 * the installed app, so only genuine AUTRIX builds can update it.
 */
@Singleton
class UpdateRepository @Inject constructor(@ApplicationContext private val context: Context) : UpdateSource {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    override val state: StateFlow<UpdateState> = _state.asStateFlow()
    private var job: Job? = null
    private var lastCheckMillis = 0L

    /** This edition's file on the release page: the installable edition or the full debug one. */
    private val assetName = if (BuildConfig.MEDIA_ACCESS) "autrix-full-debug.apk" else "autrix.apk"

    init { instance = this }

    override fun check(quiet: Boolean) {
        if (job?.isActive == true) return
        if (quiet && System.currentTimeMillis() - lastCheckMillis < QUIET_CHECK_EVERY_MS) return
        when (_state.value) { is UpdateState.Downloading, is UpdateState.Installing -> return; else -> Unit }
        job = scope.launch {
            if (!quiet) _state.value = UpdateState.Checking
            _state.value = try {
                val body = get(RELEASES_API)
                lastCheckMillis = System.currentTimeMillis()
                parseLatestRelease(body, BuildConfig.VERSION_NAME, assetName)?.let { UpdateState.Available(it) }
                    ?: UpdateState.UpToDate(lastCheckMillis)
            } catch (e: Exception) {
                if (quiet) UpdateState.Idle else UpdateState.Failed(e.message ?: "Could not reach the update server.", null)
            }
        }
    }

    override fun downloadAndInstall() {
        val update = when (val s = _state.value) {
            is UpdateState.Available -> s.update
            is UpdateState.NeedsPermission -> s.update
            is UpdateState.Failed -> s.update ?: return
            else -> return
        }
        if (job?.isActive == true) return
        if (!context.packageManager.canRequestPackageInstalls()) {
            // First update only: take the driver straight to Android's switch; coming back continues.
            _state.value = UpdateState.NeedsPermission(update)
            openInstallPermissionSettings()
            return
        }
        job = scope.launch {
            try {
                val file = download(update)
                _state.value = UpdateState.Installing(update)
                install(file)
            } catch (e: Exception) {
                _state.value = UpdateState.Failed(e.message ?: "The update could not be downloaded.", update)
            }
        }
    }

    /** Back from Android's settings: if installs are now allowed, carry on with the update. */
    fun continueAfterPermission() {
        if (_state.value is UpdateState.NeedsPermission && context.packageManager.canRequestPackageInstalls()) downloadAndInstall()
    }

    override fun openInstallPermissionSettings() {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "AUTRIX-updater")
        try {
            if (c.responseCode != 200) throw IllegalStateException("Update server answered ${c.responseCode}.")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun download(update: AvailableUpdate): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // only ever keep the one being installed
        val file = File(dir, "autrix-${update.version}.apk")
        val digest = MessageDigest.getInstance("SHA-256")
        var url = URL(update.url)
        var c: HttpURLConnection
        // GitHub answers with a redirect to its file host; follow a few, HTTPS only.
        var hops = 0
        while (true) {
            c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "AUTRIX-updater")
            val code = c.responseCode
            if (code in 300..399 && hops < 5) {
                val next = URL(url, c.getHeaderField("Location"))
                c.disconnect()
                if (next.protocol != "https") throw IllegalStateException("Refused an insecure download address.")
                url = next; hops++; continue
            }
            if (code != 200) throw IllegalStateException("Download failed (server answered $code).")
            break
        }
        try {
            val total = c.contentLengthLong.takeIf { it > 0 } ?: update.sizeBytes
            var done = 0L
            var lastShown = -1
            c.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        done += n
                        val pct = if (total > 0) (done * 100 / total).toInt() else 0
                        if (pct != lastShown) { lastShown = pct; _state.value = UpdateState.Downloading(update, pct / 100f) }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        if (update.sha256 != null && sha != update.sha256) {
            file.delete()
            throw IllegalStateException("The downloaded file did not match the release. Nothing was installed.")
        }
        return file
    }

    private fun install(file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input ->
                session.openWrite("autrix.apk", 0, file.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val status = PendingIntent.getBroadcast(
                context, id,
                Intent(context, UpdateInstallReceiver::class.java).setAction(ACTION_INSTALL_STATUS).setPackage(context.packageName),
                flags,
            )
            session.commit(status.intentSender)
        }
    }

    internal fun onInstallStatus(intent: Intent) {
        val update = (_state.value as? UpdateState.Installing)?.update
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            // On success Android restarts AUTRIX as the new version, so there is nothing more to show.
            PackageInstaller.STATUS_SUCCESS -> _state.value = UpdateState.Idle
            PackageInstaller.STATUS_FAILURE_ABORTED -> _state.value = update?.let { UpdateState.Available(it) } ?: UpdateState.Idle
            else -> _state.value = UpdateState.Failed(
                intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)?.let { "Android did not install the update: $it" }
                    ?: "Android did not install the update.",
                update,
            )
        }
    }

    companion object {
        @Volatile internal var instance: UpdateRepository? = null
    }
}

/** Receives the installer's answer for the update session AUTRIX started. Not exported. */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        UpdateRepository.instance?.onInstallStatus(intent)
    }
}
