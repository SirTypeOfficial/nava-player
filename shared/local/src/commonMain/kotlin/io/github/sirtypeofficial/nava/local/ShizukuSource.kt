// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

/**
 * Optional read of Telegram's private download tree.
 * Android 11+ hides `Android/data`, and Android 13+ does not grant it through SAF.
 * Shizuku's shell user can read it. API 23 is the oldest Shizuku supports; this app's
 * minSdk is higher, and the state still exists so a probe can say "not applicable".
 */
enum class ShizukuAvailability {
    NotApplicable,
    NotInstalled,
    NotRunning,
    PermissionNeeded,
    Connected,
}

data class AudioCandidateRecord(
    val path: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)


const val SHIZUKU_PLAYBACK_AUTHORITY: String = "io.github.sirtypeofficial.nava.telegram.audio"

fun shizukuAvailability(
    sdkInt: Int,
    installed: Boolean,
    binderAlive: Boolean,
    preV11: Boolean,
    permissionGranted: Boolean,
): ShizukuAvailability {
    if (sdkInt < 23) return ShizukuAvailability.NotApplicable
    if (!installed) return ShizukuAvailability.NotInstalled
    if (!binderAlive || preV11) return ShizukuAvailability.NotRunning
    if (!permissionGranted) return ShizukuAvailability.PermissionNeeded
    return ShizukuAvailability.Connected
}

fun availabilityAfterBinderDeath(current: ShizukuAvailability): ShizukuAvailability = when (current) {
    ShizukuAvailability.NotApplicable, ShizukuAvailability.NotInstalled -> current
    else -> ShizukuAvailability.NotRunning
}

/**
 * True only after symlink and `..` resolution. The caller passes the canonical path.
 * Accepts a known Telegram tree on device storage (`/storage`, `/mnt`, `/sdcard`, `/data/media`).
 */
fun isAllowedTelegramDataPath(canonicalPath: String): Boolean {
    val normalized = canonicalPath.replace('\\', '/')
    if (normalized.indexOf('\u0000') >= 0) return false
    val segments = normalized.split('/')
    if (segments.any { it == "." || it == ".." }) return false
    if (!hasDeviceStoragePrefix(segments)) return false
    return TelegramDownloadLocations.classify(normalized) != null
}

fun telegramDataRoots(): List<String> = telegramAbsoluteRoots(defaultEmulatedVolumes())

private fun hasDeviceStoragePrefix(segments: List<String>): Boolean {
    val parts = segments.filter { it.isNotEmpty() }
    val first = parts.firstOrNull()?.lowercase() ?: return false
    if (first == "storage" || first == "mnt" || first == "sdcard") return true
    return first == "data" && parts.getOrNull(1)?.lowercase() == "media"
}

fun pageAudioCandidates(
    files: List<AudioCandidateRecord>,
    sinceMillis: Long,
    offset: Int,
    limit: Int,
): List<AudioCandidateRecord> {
    if (limit <= 0 || offset < 0) return emptyList()
    val fresh = if (sinceMillis <= 0L) files else files.filter { it.lastModifiedMs >= sinceMillis }
    if (offset >= fresh.size) return emptyList()
    return fresh.drop(offset).take(limit)
}

fun filterTelegramCandidates(
    files: List<AudioCandidateRecord>,
    sinceMillis: Long,
    offset: Int,
    limit: Int,
    canonical: (String) -> String,
): List<AudioCandidateRecord> {
    val allowed = ArrayList<AudioCandidateRecord>(files.size)
    val seen = HashSet<String>()
    for (file in files) {
        val resolved = runCatching { canonical(file.path) }.getOrNull() ?: continue
        if (!seen.add(resolved)) continue
        if (!isAllowedTelegramDataPath(resolved)) continue
        allowed += if (resolved == file.path) file else file.copy(path = resolved)
    }
    return pageAudioCandidates(allowed, sinceMillis, offset, limit)
}

fun shizukuPlaybackUri(path: String): String =
    "content://$SHIZUKU_PLAYBACK_AUTHORITY/file?path=${encodeQuery(path)}"

fun isShizukuPlaybackUri(uri: String?): Boolean =
    uri != null && uri.startsWith("content://$SHIZUKU_PLAYBACK_AUTHORITY/file?path=")

fun pathFromShizukuPlaybackUri(uri: String): String? {
    val marker = "content://$SHIZUKU_PLAYBACK_AUTHORITY/file?path="
    if (!uri.startsWith(marker)) return null
    return decodeQuery(uri.removePrefix(marker).substringBefore('#'))
}

fun relativeTelegramPath(canonicalPath: String): String {
    val marker = "/files/Telegram/"
    val index = canonicalPath.replace('\\', '/').indexOf(marker)
    if (index < 0) return canonicalPath.substringAfterLast('/')
    return canonicalPath.substring(index + marker.length)
}

fun shizukuPlaybackBlocked(uri: String?, ready: Boolean): Boolean = !ready && isShizukuPlaybackUri(uri)

private fun encodeQuery(value: String): String = buildString {
    value.encodeToByteArray().forEach { byte ->
        val bits = byte.toInt() and 0xFF
        val char = bits.toChar()
        if (char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' || char == '-' || char == '_' || char == '.' || char == '~') {
            append(char)
        } else {
            append('%')
            append(HEX[bits shr 4])
            append(HEX[bits and 0x0F])
        }
    }
}

private fun decodeQuery(value: String): String {
    val bytes = ArrayList<Byte>(value.length)
    var index = 0
    while (index < value.length) {
        val char = value[index]
        if (char == '%' && index + 2 < value.length) {
            val hex = value.substring(index + 1, index + 3)
            val decoded = hex.toIntOrNull(16)
            if (decoded == null) {
                bytes += char.code.toByte()
                index += 1
            } else {
                bytes += decoded.toByte()
                index += 3
            }
        } else if (char == '+') {
            bytes += ' '.code.toByte()
            index += 1
        } else {
            char.toString().encodeToByteArray().forEach { bytes += it }
            index += 1
        }
    }
    return bytes.toByteArray().decodeToString()
}

private const val HEX: String = "0123456789ABCDEF"
