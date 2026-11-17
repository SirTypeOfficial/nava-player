// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.ContentResolver
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import io.github.sirtypeofficial.nava.local.DocumentChild
import io.github.sirtypeofficial.nava.local.FileEntry
import io.github.sirtypeofficial.nava.local.walkDocumentTree
import io.github.sirtypeofficial.nava.settings.relativeFolderFromDocumentId

class SafAudioSource(
    private val resolver: ContentResolver,
    private val treeUri: Uri,
    override val sourceId: String,
) : ExternalAudioSource {
    override fun listFiles(sinceEpochMs: Long): Sequence<FileEntry> {
        val root = DocumentsContract.getTreeDocumentId(treeUri)
        return walkDocumentTree(root) { parent -> children(parent) }.map { child ->
            val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, child.documentId).toString()
            val relative = relativeFolderFromDocumentId(child.documentId).orEmpty()
            FileEntry(
                sourceId = sourceId,
                documentId = child.documentId,
                documentUri = documentUri,
                displayName = child.displayName,
                relativePath = relative,
                sizeBytes = child.sizeBytes,
                lastModifiedMs = child.lastModifiedMs,
                mimeType = child.mimeType,
            )
        }
    }

    override fun open(entry: FileEntry): ParcelFileDescriptor {
        val uri = Uri.parse(entry.documentUri)
        return resolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("unreadable")
    }

    private fun children(parentId: String): List<DocumentChild> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val rows = ArrayList<DocumentChild>()
        resolver.query(uri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                rows += DocumentChild(
                    documentId = cursor.getString(idCol).orEmpty(),
                    displayName = cursor.getString(nameCol).orEmpty(),
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                    sizeBytes = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L,
                    lastModifiedMs = if (modifiedCol >= 0 && !cursor.isNull(modifiedCol)) cursor.getLong(modifiedCol) else 0L,
                )
            }
        }
        return rows
    }
}
