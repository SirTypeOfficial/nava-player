// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.dedup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DuplicateDetectionTest {
    @Test
    fun l1SameRemoteIdIsOneCluster() {
        val result = detect(input(copy("a", remote = "rid", title = "One"), copy("b", remote = "rid", title = "Two")))
        val cluster = result.clusters.single()
        assertEquals(EdgeLevel.L1, cluster.level)
        assertEquals(listOf("a", "b"), cluster.memberIds)
        assertEquals(1, result.edges.size)
        assertEquals(EdgeLevel.L1, result.edges.single().level)
    }

    @Test
    fun linkedLocalCopyIsOneClusterAndPrefersTheLocalFile() {
        val result = detect(
            input(
                copy(
                    "tg",
                    remote = "file-1",
                    title = "Remote title",
                    artists = listOf("Other"),
                    size = 4_096,
                    local = false,
                    duration = 10_000,
                    linked = "disk",
                ),
                copy("disk", title = "On disk", artists = listOf("Ada"), size = 4_096, local = true, duration = 180_000),
            ),
        )
        val cluster = result.clusters.single()
        assertEquals(listOf("disk", "tg"), cluster.memberIds)
        assertEquals("disk", cluster.preferredId)
        assertEquals(EdgeLevel.L1, cluster.level)
    }

    @Test
    fun telegramMatchesLocalOnSizeDurationTitleAndPrefersLocal() {
        val result = detect(
            input(
                copy(
                    "tg",
                    remote = "file-1",
                    title = "Song",
                    artists = listOf("Other"),
                    size = 4_096,
                    local = false,
                    duration = 180_000,
                ),
                copy("disk", title = "Song", artists = listOf("Ada"), size = 4_096, local = true, duration = 180_000),
            ),
        )
        val cluster = result.clusters.single()
        assertEquals(listOf("disk", "tg"), cluster.memberIds)
        assertEquals("disk", cluster.preferredId)
    }

    @Test
    fun sameSongPrefersTheTelegramDownloadOverTheMusicFolderCopy() {
        val result = detect(
            input(
                copy("disk", title = "Night", artists = listOf("Ada"), size = 8_000, local = true, duration = 180_000, album = "Hits"),
                copy(
                    "tg-file",
                    title = "Night",
                    artists = listOf("Ada"),
                    size = 8_000,
                    local = true,
                    duration = 180_000,
                    album = "Hits",
                    telegramLocal = true,
                ),
            ),
        )
        assertEquals("tg-file", result.clusters.single().preferredId)
    }

    @Test
    fun differentSizeDoesNotMergeTelegramWithLocalWhenArtistsDiffer() {
        val result = detect(
            input(
                copy("tg", remote = "file-1", title = "Song", artists = listOf("Other"), size = 100, local = false),
                copy("disk", title = "Song", artists = listOf("Ada"), size = 200, local = true),
            ),
        )
        assertTrue(result.clusters.isEmpty())
    }

    @Test
    fun localCopiesWithTheSameTagsAndSizeAreCertainWithoutAHash() {
        val result = detect(
            input(
                copy("a", title = "Tone A", artists = listOf("Ada"), album = "Ones", size = 8_000, duration = 180_000, hash = null),
                copy("b", title = "Tone A", artists = listOf("Ada"), album = "Ones", size = 8_000, duration = 181_000, hash = null),
            ),
        )
        assertEquals(EdgeLevel.L2, result.clusters.single().level)
        assertEquals(listOf("a", "b"), result.clusters.single().memberIds)
    }

    @Test
    fun filenameTitlesWithEqualSizeAreLocalDuplicates() {
        val result = detect(
            input(
                copy(
                    "a",
                    title = "local_tone_a",
                    fileName = "/sdcard/Music/local_tone_a.mp3",
                    artists = listOf("Ada"),
                    album = "Ones",
                    size = 8_000,
                    duration = 180_000,
                    hash = null,
                ),
                copy(
                    "b",
                    title = "dup_of_tone_a",
                    fileName = "/sdcard/Music/dup_of_tone_a.mp3",
                    artists = listOf("Ada"),
                    album = "Ones",
                    size = 8_000,
                    duration = 180_000,
                    hash = null,
                ),
            ),
        )
        assertEquals(1, result.clusters.size)
        assertEquals(EdgeLevel.L2, result.clusters.single().level)
        val hidden = applyHide(result.let { input ->
            listOf(
                copy("a", clusterId = result.clusters.single().id),
                copy("b", clusterId = result.clusters.single().id),
            )
        }, HideMode.HideDuplicates, mapOf(result.clusters.single().id to result.clusters.single().preferredId))
        assertEquals(1, hidden.size)
    }

    @Test
    fun differentAlbumsStaySeparate() {
        val result = detect(
            input(
                copy("a", title = "Song", album = "Ones", duration = 180_000),
                copy("b", title = "Song", album = "Twos", duration = 180_000),
            ),
        )
        assertTrue(result.edges.isEmpty())
    }

    @Test
    fun l2SameSizeAndFastHash() {
        val result = detect(
            input(
                copy("a", title = "One", size = 9, hash = "abc"),
                copy("b", title = "Two", size = 9, hash = "abc"),
            ),
        )
        assertEquals(EdgeLevel.L2, result.clusters.single().level)
        assertEquals(listOf("a", "b"), result.clusters.single().memberIds)
    }

    @Test
    fun l3ArabicYehMatchesPersian() {
        val result = detect(
            input(
                copy("a", title = "\u06CC\u0647 \u0647\u0646\u062F\u0648\u0646\u0647", duration = 180_000),
                copy("b", title = "\u064A\u0647 \u0647\u0646\u062F\u0648\u0646\u0647", duration = 181_000),
            ),
        )
        assertEquals(EdgeLevel.L3, result.clusters.single().level)
    }

    @Test
    fun durationOutsideToleranceHasNoEdge() {
        val result = detect(
            input(
                copy("a", title = "Song", duration = 180_000),
                copy("b", title = "Song", duration = 183_000),
            ),
        )
        assertTrue(result.edges.isEmpty())
        assertTrue(result.clusters.isEmpty())
    }

    @Test
    fun remixKeywordBlocksL3() {
        val result = detect(input(copy("a", title = "Song"), copy("b", title = "Song (Remix)")))
        assertTrue(result.edges.none { it.level == EdgeLevel.L3 })
    }

    @Test
    fun matchingLiveKeywordIsL3() {
        val result = detect(input(copy("a", title = "Song (Live)"), copy("b", title = "Song (Live)")))
        assertEquals(setOf("live"), l3Key(copy("a", title = "Song (Live)")).keywords)
        assertEquals(EdgeLevel.L3, result.edges.single().level)
    }

    @Test
    fun shortCoreWithoutArtistHasNoEdge() {
        val result = detect(input(copy("a", title = "Hi", artists = emptyList()), copy("b", title = "Hi", artists = emptyList())))
        assertTrue(result.edges.isEmpty())
    }

    @Test
    fun trackNumberTitleWithoutArtistHasNoEdge() {
        val result = detect(
            input(
                copy("a", title = "Track 01", artists = emptyList()),
                copy("b", title = "Track 01", artists = emptyList()),
            ),
        )
        assertTrue(result.edges.isEmpty())
    }

    @Test
    fun localOrDownloadedWinsBeforeBitrate() {
        val result = detect(
            input(
                copy("local", remote = "r", local = true, lossless = false, bitrate = 128_000),
                copy("mp3", remote = "r", local = false, lossless = false, bitrate = 320_000),
            ),
        )
        assertEquals("local", result.clusters.single().preferredId)
        assertEquals(false, result.clusters.single().manualPreferred)
    }

    @Test
    fun losslessWinsBeforeBitrate() {
        val result = detect(
            input(
                copy("flac", remote = "r", local = true, lossless = true, bitrate = 700_000),
                copy("mp3", remote = "r", local = true, lossless = false, bitrate = 320_000),
            ),
        )
        assertEquals("flac", result.clusters.single().preferredId)
    }

    @Test
    fun equalRulesUseLexicographicCopyId() {
        val result = detect(
            input(
                copy("b", remote = "r", bitrate = 1, time = 5),
                copy("a", remote = "r", bitrate = 1, time = 5),
            ),
        )
        assertEquals("a", result.clusters.single().preferredId)
    }

    @Test
    fun pinBeatsRules() {
        val result = detect(
            DedupInput(
                copies = listOf(
                    copy("local", remote = "r", local = true),
                    copy("mp3", remote = "r", local = false),
                ),
                previousClusterByCopy = mapOf("local" to "c1", "mp3" to "c1"),
                manualPreferred = mapOf("c1" to "mp3"),
            ),
        ) { "other" }
        val cluster = result.clusters.single()
        assertEquals("c1", cluster.id)
        assertEquals("mp3", cluster.preferredId)
        assertTrue(cluster.manualPreferred)
    }

    @Test
    fun forbiddenPairIsNotClustered() {
        val result = detect(input(copy("a", remote = "r"), copy("b", remote = "r"), forbidden = setOf("a" to "b")))
        assertTrue(result.clusters.none { "a" in it.memberIds && "b" in it.memberIds })
    }

    @Test
    fun forbiddenPairSplitsAnIndirectPath() {
        val result = detect(
            input(
                copy("a", remote = "r", title = "Song"),
                copy("b", remote = "r", title = "Song"),
                copy("c", title = "Song"),
                forbidden = setOf("a" to "c"),
            ),
        )
        assertTrue(result.clusters.none { "a" in it.memberIds && "c" in it.memberIds })
        assertTrue(result.clusters.any { it.memberIds.containsAll(listOf("a", "b")) })
    }

    @Test
    fun hideKeepsPreferredAndPreservesOrder() {
        val rows = listOf(
            copy("p", clusterId = "c"),
            copy("x", clusterId = "c"),
            copy("solo", title = "Other"),
            copy("y", clusterId = "c"),
        )
        val hidden = applyHide(rows, HideMode.HideDuplicates, mapOf("c" to "p"))
        assertEquals(listOf("p", "solo"), hidden.map { it.id })
    }

    @Test
    fun showAllReturnsEveryRow() {
        val rows = listOf(copy("a", clusterId = "c"), copy("b", clusterId = "c"))
        assertEquals(rows, applyHide(rows, HideMode.ShowAll, mapOf("c" to "a")))
    }

    @Test
    fun rebuildReusesClusterId() {
        val copies = listOf(copy("a", remote = "r"), copy("b", remote = "r"))
        val ids = Ids()
        val first = detect(input(*copies.toTypedArray()), ids::next)
        val id = first.clusters.single().id
        val second = detect(
            DedupInput(copies, previousClusterByCopy = mapOf("a" to id, "b" to id)),
            ids::next,
        )
        assertEquals(id, second.clusters.single().id)
        assertEquals("c0", id)
    }

    @Test
    fun majorityReplacementIssuesANewId() {
        val copies = listOf(
            copy("a", remote = "r"),
            copy("e", remote = "r"),
            copy("f", remote = "r"),
            copy("g", remote = "r"),
        )
        val result = detect(
            DedupInput(
                copies,
                previousClusterByCopy = mapOf("a" to "old", "b" to "old", "c" to "old", "d" to "old"),
            ),
        ) { "new" }
        assertEquals("new", result.clusters.single().id)
    }

    @Test
    fun emptyXxHash64IsTheKnownVector() {
        assertEquals("ef46db3751d8e999", xxHash64Hex(byteArrayOf()))
        assertEquals("ef46db3751d8e999", xxHash64(byteArrayOf()).toString(16))
    }

    @Test
    fun fastHashAppendsBigEndianSize() {
        val hashed = fastHash(0, byteArrayOf(), byteArrayOf())
        assertEquals(16, hashed.length)
        assertEquals(xxHash64Hex(ByteArray(8)), hashed)
        assertEquals(fastHash(4, byteArrayOf(1, 2), byteArrayOf(3)), fastHash(4, byteArrayOf(1, 2), byteArrayOf(3)))
    }

    @Test
    fun zwnjInArtistMatchesTheSpacedName() {
        val withJoiner = copy("a", artists = listOf("\u0639\u0644\u06CC\u200C\u0631\u0636\u0627"), title = "\u0622\u0647\u0646\u06AF \u0628\u0644\u0646\u062F")
        val spaced = copy("b", artists = listOf("\u0639\u0644\u06CC \u0631\u0636\u0627"), title = "\u0622\u0647\u0646\u06AF \u0628\u0644\u0646\u062F")
        assertEquals(l3Key(withJoiner), l3Key(spaced))
        assertEquals(1, detect(input(withJoiner, spaced)).clusters.size)
    }

    @Test
    fun sixCopiesInOneBucketStillGetEdges() {
        val copies = (1..6).map { copy("c$it", remote = "same", title = "T$it") }
        val result = detect(input(*copies.toTypedArray()))
        assertEquals(15, result.edges.size)
        assertEquals(6, result.clusters.single().memberIds.size)
    }

    @Test
    fun nullHashAndZeroSizeDoNotMakeL2() {
        assertTrue(detect(input(copy("a", title = "One", size = 4, hash = null), copy("b", title = "Two", size = 4, hash = null))).edges.isEmpty())
        assertTrue(detect(input(copy("a", title = "One", size = 4, hash = "aa"), copy("b", title = "Two", size = 4, hash = null))).edges.isEmpty())
        assertTrue(detect(input(copy("a", title = "One", size = 0, hash = "aa"), copy("b", title = "Two", size = 0, hash = "aa"))).edges.isEmpty())
    }

    @Test
    fun emptyRemoteIdDoesNotMakeL1() {
        assertTrue(detect(input(copy("a", remote = "", title = "One"), copy("b", remote = "", title = "Two"))).edges.isEmpty())
    }

    @Test
    fun fuzzyTitlesAreNotEdges() {
        val result = detect(input(copy("a", title = "colorful"), copy("b", title = "colourful")))
        assertTrue(result.edges.isEmpty())
    }

    @Test
    fun nullBitrateLosesToAKnownBitrate() {
        val result = detect(
            input(
                copy("known", remote = "r", bitrate = 128_000),
                copy("missing", remote = "r", bitrate = null),
            ),
        )
        assertEquals("known", result.clusters.single().preferredId)
    }

    @Test
    fun crossSourcePrefersTheRicherLocalCopy() {
        val local = copy("local", title = "Night", artists = listOf("Ada"), duration = 180_000, tagScore = 4, album = "Hits")
        val telegram = copy("telegram", title = "Night", artists = listOf("Ada"), duration = 181_000, tagScore = 0)
        val result = detect(input(local, telegram))
        assertEquals(1, result.clusters.size)
        assertEquals("local", result.clusters.single().preferredId)
    }

    @Test
    fun richerTagsWinWhenEarlierRulesTie() {
        val result = detect(
            input(
                copy("rich", remote = "r", bitrate = 128_000, tagScore = 4),
                copy("plain", remote = "r", bitrate = 128_000, tagScore = 0),
            ),
        )
        assertEquals("rich", result.clusters.single().preferredId)
    }

    @Test
    fun featSuffixIsIgnoredAndLeadingIndexIsDropped() {
        val withGuest = copy("a", artists = listOf("Ada feat Bob"), title = "01 Song Name")
        val plain = copy("b", artists = listOf("Ada"), title = "Song Name")
        assertEquals(l3Key(plain).artist, l3Key(withGuest).artist)
        assertEquals(l3Key(plain).core, l3Key(withGuest).core)
        assertEquals(1, detect(input(withGuest, plain)).clusters.size)
    }

    @Test
    fun zeroDurationIsNotL3() {
        assertTrue(detect(input(copy("a", duration = 0), copy("b", duration = 0))).edges.isEmpty())
    }

    @Test
    fun promoJunkUsesTheSameDuplicateKey() {
        val result = detect(
            input(
                copy(
                    "a",
                    title = "Night :::Myteh-Song.biz::",
                    artists = listOf("Ada |@musicstar2|"),
                    album = "Hits [BargMusic18.Com - BargMusic.Com]",
                    duration = 180_000,
                    size = 8_000,
                ),
                copy(
                    "b",
                    title = "Night",
                    artists = listOf("@AHNGE_SISTEMI تلگرام Ada"),
                    album = "Hits",
                    duration = 180_000,
                    size = 9_000,
                ),
            ),
        )
        assertEquals(setOf("a", "b"), result.clusters.single().memberIds.toSet())
    }

    @Test
    fun blankTitleUsesFileNameStem() {
        val fromFile = copy("a", title = "", fileName = "Song.mp3")
        val titled = copy("b", title = "Song")
        assertEquals(l3Key(titled).core, l3Key(fromFile).core)
        assertNull(detect(input(copy("solo", title = "Only"))).clusters.firstOrNull())
    }

    @Test
    fun xxHash64OfAShortStringMatchesTheReferenceVector() {
        assertEquals("d24ec4f1a98c6e5b", xxHash64Hex("a".encodeToByteArray()))
        assertEquals("44bc2cf5ad770999", xxHash64Hex("abc".encodeToByteArray()))
    }
}

private class Ids {
    private var next = 0
    fun next(): String = "c${next++}"
}

private fun input(vararg copies: DedupCopy, forbidden: Set<Pair<String, String>> = emptySet()) =
    DedupInput(copies.toList(), forbiddenPairs = forbidden)

private fun detect(input: DedupInput, newId: () -> String = Ids()::next): DedupResult = rebuild(input, newId)

private fun copy(
    id: String,
    remote: String = "",
    title: String = "Song",
    artists: List<String> = listOf("Ada"),
    duration: Long = 180_000,
    size: Long? = null,
    hash: String? = null,
    local: Boolean = true,
    lossless: Boolean = false,
    bitrate: Int? = 128_000,
    tagScore: Int = 0,
    time: Long = 0,
    fileName: String? = null,
    clusterId: String? = null,
    linked: String? = null,
    album: String? = null,
    telegramLocal: Boolean = false,
) = DedupCopy(
    id = id,
    remoteUniqueId = remote,
    sizeBytes = size,
    fastHash = hash,
    title = title,
    fileName = fileName,
    artists = artists,
    durationMs = duration,
    downloadedOrLocal = local,
    lossless = lossless,
    bitrateBps = bitrate,
    tagScore = tagScore,
    timeEpochMs = time,
    clusterId = clusterId,
    linkedCopyId = linked,
    album = album,
    telegramLocal = telegramLocal,
)
