// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.os.Parcel
import android.os.Parcelable

data class AudioCandidate(
    val path: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
) : Parcelable {
    private constructor(parcel: Parcel) : this(
        path = parcel.readString().orEmpty(),
        sizeBytes = parcel.readLong(),
        lastModifiedMs = parcel.readLong(),
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(path)
        parcel.writeLong(sizeBytes)
        parcel.writeLong(lastModifiedMs)
    }

    override fun describeContents(): Int = 0

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<AudioCandidate> = object : Parcelable.Creator<AudioCandidate> {
            override fun createFromParcel(parcel: Parcel): AudioCandidate = AudioCandidate(parcel)
            override fun newArray(size: Int): Array<AudioCandidate?> = arrayOfNulls(size)
        }
    }
}
