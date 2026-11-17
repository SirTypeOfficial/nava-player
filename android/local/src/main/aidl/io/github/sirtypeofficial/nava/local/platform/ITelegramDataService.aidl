// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform;

import android.os.ParcelFileDescriptor;
import io.github.sirtypeofficial.nava.local.platform.AudioCandidate;

interface ITelegramDataService {
    List<AudioCandidate> listAudioCandidates(in List<String> rootPaths, long sinceMillis, int offset, int limit);
    ParcelFileDescriptor openFile(String path);
    void destroy();
}
