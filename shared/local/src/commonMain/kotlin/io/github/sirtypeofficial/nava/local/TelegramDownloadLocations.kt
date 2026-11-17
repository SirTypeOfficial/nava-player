// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local

enum class TelegramFolderKind {
    Audio,
    Documents,
    Files,
    Music,
    Download,
}

data class TelegramDownloadSource(
    val clientPackage: String?,
    val folder: TelegramFolderKind,
)

object TelegramDownloadLocations {
    const val DOWNLOADED_SOURCE: String = "telegram_downloaded"

    /** Document id for the official client's media directory. Used as EXTRA_INITIAL_URI. */
    const val OFFICIAL_TREE_DOCUMENT_ID: String =
        "primary:Android/media/org.telegram.messenger/Telegram"

    val clientPackages: Set<String> = setOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.telegram.messenger.beta",
        "org.telegram.plus",
        "org.thunderdog.challegram",
        "tw.nekomimi.nekogram",
        "nekox.messenger",
        "xyz.nextalone.nagram",
        "com.exteragram.messenger",
    )

    const val MUSIC_TREE_DOCUMENT_ID: String = "primary:Music/Telegram"
    const val DOWNLOAD_TREE_DOCUMENT_ID: String = "primary:Download/Telegram"

    /** Reserved for the Shizuku-backed lister. This build does not open those files. */
    const val SHIZUKU_SOURCE_ID: String = "shizuku"

    fun classify(relativePathOrAbsolutePath: String): TelegramDownloadSource? {
        val segments = pathSegments(relativePathOrAbsolutePath)
        if (segments.isEmpty()) return null
        val lower = segments.map { it.lowercase() }
        if (underAndroidData(lower)) return null
        mediaPackage(lower)?.let { return it }
        downloadRoot(lower)?.let { return it }
        legacyTelegram(lower)?.let { return it }
        sharedStorageTelegram(lower)?.let { return it }
        return genericFolder(lower)
    }

    /**
     * Public Telegram save folders and Android/media trees stay in the library even when
     * the include list points somewhere else. Android/data is never included here.
     */
    fun isAlwaysIndexedTelegramPath(path: String): Boolean {
        if (path.isBlank()) return false
        val lower = pathSegments(path).map { it.lowercase() }
        if (underAndroidData(lower)) return false
        return classify(path) != null
    }

    fun sourceKindForPaths(displayPath: String, relativeFolder: String): String {
        if (classify(displayPath) != null || classify(relativeFolder) != null) return DOWNLOADED_SOURCE
        return "mediaStore"
    }

    private fun mediaPackage(lower: List<String>): TelegramDownloadSource? {
        for (index in 0 until lower.size - 3) {
            if (lower[index] != "android" || lower[index + 1] != "media") continue
            if (lower[index + 3] != "telegram") continue
            val kind = folderKind(lower.getOrNull(index + 4)) ?: TelegramFolderKind.Download
            val pkg = lower[index + 2]
            val client = pkg.takeIf { '.' in it }
            return TelegramDownloadSource(client, kind)
        }
        return null
    }

    private fun sharedStorageTelegram(lower: List<String>): TelegramDownloadSource? {
        if (underAndroidMedia(lower) || underAndroidData(lower)) return null
        for (index in lower.indices) {
            if (lower[index] != "telegram") continue
            val parent = lower.getOrNull(index - 1)
            val kind = when (parent) {
                "music" -> TelegramFolderKind.Music
                "download", "downloads" -> TelegramFolderKind.Download
                else -> folderKind(lower.getOrNull(index + 1)) ?: TelegramFolderKind.Download
            }
            return TelegramDownloadSource("org.telegram.messenger", kind)
        }
        return null
    }

    private fun underAndroidData(lower: List<String>): Boolean = underPair(lower, "android", "data")

    private fun underAndroidMedia(lower: List<String>): Boolean = underPair(lower, "android", "media")

    private fun underPair(lower: List<String>, first: String, second: String): Boolean {
        for (index in 0 until lower.size - 1) {
            if (lower[index] == first && lower[index + 1] == second) return true
        }
        return false
    }

    private fun downloadRoot(lower: List<String>): TelegramDownloadSource? {
        for (index in 0 until lower.size - 1) {
            if (lower[index] != "download" && lower[index] != "downloads") continue
            val client = when (lower[index + 1]) {
                "telegram" -> "org.telegram.messenger"
                "nekogram" -> "tw.nekomimi.nekogram"
                "telegram x" -> "org.thunderdog.challegram"
                else -> null
            } ?: continue
            return TelegramDownloadSource(client, TelegramFolderKind.Download)
        }
        return null
    }

    private fun legacyTelegram(lower: List<String>): TelegramDownloadSource? {
        for (index in 0 until lower.size - 1) {
            if (lower[index] != "telegram") continue
            val kind = folderKind(lower[index + 1]) ?: continue
            return TelegramDownloadSource("org.telegram.messenger", kind)
        }
        return null
    }

    private fun genericFolder(lower: List<String>): TelegramDownloadSource? {
        for (segment in lower) {
            val kind = folderKind(segment) ?: continue
            return TelegramDownloadSource(clientPackage = null, folder = kind)
        }
        return null
    }

    private fun folderKind(segment: String?): TelegramFolderKind? = when (segment) {
        "telegram audio" -> TelegramFolderKind.Audio
        "telegram documents" -> TelegramFolderKind.Documents
        "telegram files" -> TelegramFolderKind.Files
        "telegram music" -> TelegramFolderKind.Music
        else -> null
    }

    private fun pathSegments(raw: String): List<String> {
        var value = raw.trim().replace('\\', '/')
        if (value.isEmpty()) return emptyList()
        value = if (value.startsWith("content:", ignoreCase = true)) {
            // Take the still-encoded document id before decoding, so its "/" are not split early.
            val doc = value.lastIndexOf("/document/")
            val tree = value.lastIndexOf("/tree/")
            val id = when {
                doc >= 0 -> value.substring(doc + "/document/".length)
                tree >= 0 -> value.substring(tree + "/tree/".length)
                else -> value.substringAfterLast('/')
            }
            percentDecode(id)
        } else {
            percentDecode(value)
        }
        val colon = value.indexOf(':')
        if (colon > 0 && !value.startsWith("/") && '/' !in value.substring(0, colon)) {
            value = value.substring(colon + 1)
        }
        return value.split('/').filter { it.isNotBlank() }
    }

    private fun percentDecode(value: String): String = value
        .replace("%3A", ":", ignoreCase = true)
        .replace("%2F", "/", ignoreCase = true)
        .replace("%5C", "/", ignoreCase = true)
        .replace("%20", " ")
}
