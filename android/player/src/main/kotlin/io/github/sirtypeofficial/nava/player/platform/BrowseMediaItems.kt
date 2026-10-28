// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService

@OptIn(UnstableApi::class)
internal fun browseLabels(context: Context): BrowseLabels = BrowseLabels(
    root = context.getString(R.string.auto_root),
    home = context.getString(R.string.auto_home),
    recent = context.getString(R.string.auto_recent),
    mostPlayed = context.getString(R.string.auto_most),
    recentlyAdded = context.getString(R.string.auto_added),
    playlists = context.getString(R.string.auto_playlists),
    albums = context.getString(R.string.auto_albums),
    artists = context.getString(R.string.auto_artists),
    songs = context.getString(R.string.auto_songs),
    favorites = context.getString(R.string.auto_favorites),
)

@OptIn(UnstableApi::class)
internal fun BrowseEntry.toMediaItem(): MediaItem {
    val display = playbackTitle(title, null, id).ifBlank { title }
    val metadata = MediaMetadata.Builder()
        .setTitle(display)
        .setDisplayTitle(display)
        .setIsBrowsable(browsable)
        .setIsPlayable(playable)
        .setMediaType(mediaType.toMedia3())
        .apply {
            if (!subtitle.isNullOrBlank()) {
                setSubtitle(subtitle)
                if (mediaType == BrowseMediaType.Song) setArtist(subtitle)
            }
            if (mediaType == BrowseMediaType.Song) {
                album?.takeIf { it.isNotBlank() }?.let { setAlbumTitle(it) }
                albumArtist?.takeIf { it.isNotBlank() }?.let { setAlbumArtist(it) }
                if (durationMs > 0L) setDurationMs(durationMs)
            }
            artworkUri?.let { setArtworkUri(Uri.parse(it)) }
            childStyle?.let { setExtras(it.toStyleExtras()) }
        }
        .build()
    return MediaItem.Builder().setMediaId(id).setMediaMetadata(metadata).build()
}

@OptIn(UnstableApi::class)
internal fun ResolvedTrack.toPlayableItem(): MediaItem {
    val display = playbackTitle(title, uri, mediaId)
    val metadata = MediaMetadata.Builder()
        .setTitle(display)
        .setDisplayTitle(display)
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
        .apply {
            if (!artist.isNullOrBlank()) setArtist(artist)
            album?.takeIf { it.isNotBlank() }?.let { setAlbumTitle(it) }
            albumArtist?.takeIf { it.isNotBlank() }?.let { setAlbumArtist(it) }
            if (durationMs > 0L) setDurationMs(durationMs)
            artworkUri?.let { setArtworkUri(Uri.parse(it)) }
        }
        .build()
    return MediaItem.Builder()
        .setMediaId(mediaId)
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}

@OptIn(UnstableApi::class)
internal fun styleParams(
    params: MediaLibraryService.LibraryParams?,
    style: BrowseChildStyle?,
): MediaLibraryService.LibraryParams? {
    if (style == null) return params
    val extras = Bundle()
    params?.extras?.let(extras::putAll)
    extras.putAll(style.toStyleExtras())
    val builder = MediaLibraryService.LibraryParams.Builder().setExtras(extras)
    if (params != null) {
        builder.setOffline(params.isOffline).setRecent(params.isRecent).setSuggested(params.isSuggested)
    }
    return builder.build()
}

@OptIn(UnstableApi::class)
private fun BrowseChildStyle.toStyleExtras(): Bundle {
    val browsable = when (this) {
        BrowseChildStyle.List -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
        BrowseChildStyle.Grid -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM
        BrowseChildStyle.CategoryList -> MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_CATEGORY_LIST_ITEM
    }
    return Bundle().apply {
        putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, browsable)
        putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM)
    }
}

@OptIn(UnstableApi::class)
private fun BrowseMediaType.toMedia3(): Int = when (this) {
    BrowseMediaType.AlbumsFolder -> MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS
    BrowseMediaType.ArtistsFolder -> MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS
    BrowseMediaType.PlaylistsFolder, BrowseMediaType.Favorites -> MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
    BrowseMediaType.Playlist -> MediaMetadata.MEDIA_TYPE_PLAYLIST
    BrowseMediaType.Album -> MediaMetadata.MEDIA_TYPE_ALBUM
    BrowseMediaType.Artist -> MediaMetadata.MEDIA_TYPE_ARTIST
    BrowseMediaType.Song -> MediaMetadata.MEDIA_TYPE_MUSIC
    BrowseMediaType.Root, BrowseMediaType.Home, BrowseMediaType.SongsFolder, BrowseMediaType.Shelf ->
        MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
}
