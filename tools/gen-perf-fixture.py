#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Nava contributors

"""Write tiny tagged audio files for a host or device scan smoke.

Each file is an ID3v2 title plus one silent MPEG-1 Layer III frame.
Nothing here is copied from another music app. Output defaults to
build/perf-fixture and is not committed.

Example:
  python tools/gen-perf-fixture.py --count 5000 --out build/perf-fixture
"""

from __future__ import annotations

import argparse
import struct
import sys
from pathlib import Path


def syncsafe(size: int) -> bytes:
    return bytes(
        (
            (size >> 21) & 0x7F,
            (size >> 14) & 0x7F,
            (size >> 7) & 0x7F,
            size & 0x7F,
        )
    )


def id3_title(title: str) -> bytes:
    text = title.encode("latin-1", "replace")
    body = b"\x00" + text
    frame = b"TIT2" + struct.pack(">I", len(body)) + b"\x00\x00" + body
    return b"ID3" + bytes((3, 0, 0)) + syncsafe(len(frame)) + frame


def silent_frame() -> bytes:
    # MPEG-1 Layer III, 128 kbps, 44100 Hz, no padding, stereo. 417 bytes.
    frame_len = 417
    header = bytes((0xFF, 0xFB, 0x90, 0x00))
    return header + bytes(frame_len - len(header))


FRAME = silent_frame()


def write_file(directory: Path, index: int) -> None:
    title = f"Nava perf {index:05d}"
    path = directory / f"nava-perf-{index:05d}.mp3"
    path.write_bytes(id3_title(title) + FRAME)


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="Generate tiny tagged audio files.")
    parser.add_argument("--count", type=int, default=5000)
    parser.add_argument("--out", type=Path, default=Path("build/perf-fixture"))
    args = parser.parse_args(argv)
    if args.count < 1:
        parser.error("--count must be at least 1")
    args.out.mkdir(parents=True, exist_ok=True)
    for index in range(1, args.count + 1):
        write_file(args.out, index)
    print(f"wrote {args.count} files to {args.out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
