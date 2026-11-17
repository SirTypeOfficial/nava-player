// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform;

import android.os.ParcelFileDescriptor;
import io.github.sirtypeofficial.nava.local.AudioCandidateRecord;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Runs in Shizuku's shell process. Shizuku instantiates it and calls {@link #destroy()}
 * when the binding is dropped. It is not a manifest service.
 */
public class TelegramDataUserService extends ITelegramDataService.Stub {
    private static final int MAX_PAGE = 400;

    @Override
    public List<AudioCandidate> listAudioCandidates(
            List<String> rootPaths,
            long sinceMillis,
            int offset,
            int limit
    ) {
        int capped = Math.max(0, Math.min(limit, MAX_PAGE));
        List<String> roots = rootPaths == null ? Collections.emptyList() : rootPaths;
        List<AudioCandidateRecord> found = TelegramDataWalk.INSTANCE.list(roots, sinceMillis, offset, capped);
        ArrayList<AudioCandidate> rows = new ArrayList<>(found.size());
        for (AudioCandidateRecord record : found) {
            rows.add(new AudioCandidate(record.getPath(), record.getSizeBytes(), record.getLastModifiedMs()));
        }
        return rows;
    }

    @Override
    public ParcelFileDescriptor openFile(String path) {
        if (path == null || path.isEmpty()) return null;
        File file = TelegramDataWalk.INSTANCE.openable(path);
        if (file == null) return null;
        try {
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (IOException ignored) {
            return null;
        }
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
