// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.dedup

private const val P1 = 0x9E3779B185EBCA87uL
private const val P2 = 0xC2B2AE3D27D4EB4FuL
private const val P3 = 0x165667B19E3779F9uL
private const val P4 = 0x85EBCA77C2B2AE63uL
private const val P5 = 0x27D4EB2F165667C5uL

fun xxHash64(input: ByteArray, seed: ULong = 0uL): ULong {
    var offset = 0
    val length = input.size
    var acc: ULong
    if (length >= 32) {
        var acc1 = seed + P1 + P2
        var acc2 = seed + P2
        var acc3 = seed
        var acc4 = seed - P1
        while (offset + 32 <= length) {
            acc1 = round(acc1, read64(input, offset))
            acc2 = round(acc2, read64(input, offset + 8))
            acc3 = round(acc3, read64(input, offset + 16))
            acc4 = round(acc4, read64(input, offset + 24))
            offset += 32
        }
        acc = acc1.rotateLeft(1) + acc2.rotateLeft(7) + acc3.rotateLeft(12) + acc4.rotateLeft(18)
        acc = merge(acc, acc1)
        acc = merge(acc, acc2)
        acc = merge(acc, acc3)
        acc = merge(acc, acc4)
    } else {
        acc = seed + P5
    }
    acc += length.toULong()
    while (offset + 8 <= length) {
        acc = acc xor round(0uL, read64(input, offset))
        acc = acc.rotateLeft(27) * P1 + P4
        offset += 8
    }
    if (offset + 4 <= length) {
        acc = acc xor (read32(input, offset).toULong() * P1)
        acc = acc.rotateLeft(23) * P2 + P3
        offset += 4
    }
    while (offset < length) {
        acc = acc xor (input[offset].toUByte().toULong() * P5)
        acc = acc.rotateLeft(11) * P1
        offset += 1
    }
    acc = acc xor (acc shr 33)
    acc *= P2
    acc = acc xor (acc shr 29)
    acc *= P3
    acc = acc xor (acc shr 32)
    return acc
}

fun xxHash64Hex(input: ByteArray, seed: ULong = 0uL): String =
    xxHash64(input, seed).toString(16).padStart(16, '0')

fun fastHash(sizeBytes: Long, head: ByteArray, tail: ByteArray): String {
    val size = ByteArray(8)
    val bits = sizeBytes.toULong()
    for (index in 0 until 8) {
        size[index] = (bits shr (56 - 8 * index)).toByte()
    }
    val payload = ByteArray(head.size + tail.size + size.size)
    head.copyInto(payload, 0)
    tail.copyInto(payload, head.size)
    size.copyInto(payload, head.size + tail.size)
    return xxHash64Hex(payload)
}

private fun round(acc: ULong, input: ULong): ULong =
    (acc + input * P2).rotateLeft(31) * P1

private fun merge(acc: ULong, value: ULong): ULong =
    (acc xor round(0uL, value)) * P1 + P4

private fun read64(data: ByteArray, offset: Int): ULong {
    var value = 0uL
    for (index in 0 until 8) {
        value = value or (data[offset + index].toUByte().toULong() shl (8 * index))
    }
    return value
}

private fun read32(data: ByteArray, offset: Int): UInt {
    var value = 0u
    for (index in 0 until 4) {
        value = value or (data[offset + index].toUByte().toUInt() shl (8 * index))
    }
    return value
}
