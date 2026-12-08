package com.autrix.update

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A newer AUTRIX on the release page. [sha256] is GitHub's digest of the file, when it gives one. */
data class AvailableUpdate(val version: String, val url: String, val sizeBytes: Long, val sha256: String?)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val checkedAtMillis: Long) : UpdateState
    data class Available(val update: AvailableUpdate) : UpdateState
    data class Downloading(val update: AvailableUpdate, val fraction: Float) : UpdateState
    /** Android needs the driver to allow installs from AUTRIX once, in Settings. */
    data class NeedsPermission(val update: AvailableUpdate) : UpdateState
    /** Android's installer is open and asking the driver to confirm. */
    data class Installing(val update: AvailableUpdate) : UpdateState
    data class Failed(val reason: String, val update: AvailableUpdate?) : UpdateState
}

interface UpdateSource {
    val state: StateFlow<UpdateState>
    /** Looks for a newer version. [quiet] skips it when the last check was recent. */
    fun check(quiet: Boolean = false)
    /** Downloads the update, checks the file, then opens Android's installer. */
    fun downloadAndInstall()
    fun openInstallPermissionSettings()
}

object NoUpdates : UpdateSource {
    override val state: StateFlow<UpdateState> = MutableStateFlow(UpdateState.Idle)
    override fun check(quiet: Boolean) = Unit
    override fun downloadAndInstall() = Unit
    override fun openInstallPermissionSettings() = Unit
}

val LocalUpdates = staticCompositionLocalOf<UpdateSource> { NoUpdates }

/** Public release page this edition updates from; no account or key is involved. */
const val RELEASES_API = "https://api.github.com/repos/mkhanuser23-netizen/Autrix-OS-/releases/latest"

/**
 * Compares "0.10.2" style versions number by number; a leading "v" and anything after "-" are
 * ignored. Returns a positive number when [a] is newer than [b].
 */
fun compareVersions(a: String, b: String): Int {
    fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val x = parts(a)
    val y = parts(b)
    for (i in 0 until maxOf(x.size, y.size)) {
        val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
        if (d != 0) return d
    }
    return 0
}

@Serializable
private class GhRelease(@SerialName("tag_name") val tag: String, val draft: Boolean = false, val prerelease: Boolean = false, val assets: List<GhAsset> = emptyList())

@Serializable
private class GhAsset(val name: String, val size: Long = 0, @SerialName("browser_download_url") val url: String, val digest: String? = null)

private val json = Json { ignoreUnknownKeys = true }

/**
 * Reads GitHub's latest-release answer and returns the update for this edition ([assetName]) when it
 * is newer than [installed]; null when up to date. Throws on an answer it cannot read.
 */
fun parseLatestRelease(body: String, installed: String, assetName: String): AvailableUpdate? {
    val release = json.decodeFromString(GhRelease.serializer(), body)
    if (release.draft || release.prerelease) return null
    if (compareVersions(release.tag, installed) <= 0) return null
    val asset = release.assets.firstOrNull { it.name == assetName }
        ?: throw IllegalStateException("The new release has no $assetName yet. Try again in a few minutes.")
    if (!asset.url.startsWith("https://github.com/")) throw IllegalStateException("Unexpected download address.")
    return AvailableUpdate(
        version = release.tag.removePrefix("v"),
        url = asset.url,
        sizeBytes = asset.size,
        sha256 = asset.digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
    )
}
