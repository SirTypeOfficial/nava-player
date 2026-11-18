// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform;

import android.os.ParcelFileDescriptor;
import io.github.sirtypeofficial.nava.local.AudioCandidateRecord;
import io.github.sirtypeofficial.nava.local.TelegramAudioListingKt;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Runs in Shizuku's shell process. Shizuku instantiates it and calls {@link #destroy()}
 * when the binding is dropped. It is not a manifest service.
 */
public class TelegramDataUserService extends ITelegramDataService.Stub {
    private static final int MAX_PAGE = 400;
    private final Object cacheLock = new Object();
    private List<AudioCandidateRecord> cached = Collections.emptyList();
    private long cachedSince = Long.MIN_VALUE;
    private int cachedKey = 0;

    @Override
    public List<AudioCandidate> listAudioCandidates(
            List<String> rootPaths,
            long sinceMillis,
            int offset,
            int limit
    ) {
        int capped = Math.max(0, Math.min(limit, MAX_PAGE));
        List<String> requested = rootPaths == null ? Collections.emptyList() : rootPaths;
        String[] volumes = new File("/storage").list();
        List<String> names = volumes == null ? Collections.emptyList() : Arrays.asList(volumes);
        List<String> roots = TelegramAudioListingKt.mergeTelegramRoots(requested, names);
        List<String> all = new ArrayList<>(roots);
        all.addAll(TelegramDataWalk.INSTANCE.forkRoots(TelegramAudioListingKt.volumeRootsFromStorageNames(names)));
        List<AudioCandidateRecord> found;
        synchronized (cacheLock) {
            int key = all.hashCode();
            if (offset == 0 || cachedKey != key || cachedSince != sinceMillis) {
                cached = TelegramDataWalk.INSTANCE.collect(all, sinceMillis);
                cachedKey = key;
                cachedSince = sinceMillis;
            }
            found = TelegramDataWalk.INSTANCE.page(cached, offset, capped);
        }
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
