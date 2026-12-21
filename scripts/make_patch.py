"""Build a delta between two final, signed Lite APKs using only Python's standard library."""
import argparse
import gzip
import hashlib
import io
from pathlib import Path
import struct
import zipfile
import zlib


def delta(old, new):
    # Keep source indexes sparse so generation also works on small runners.
    index = {old[i:i+12]: i for i in range(0, len(old)-11, 4)}
    i = start = commands = 0
    while i + 12 <= len(new):
        pos = index.get(new[i:i+12])
        if pos is None:
            i += 1
            continue
        if start < i:
            yield struct.pack(">i", start-i) + new[start:i]
            commands += 1
        n = 12
        while pos+n < len(old) and i+n < len(new) and old[pos+n] == new[i+n]:
            n += 1
        yield struct.pack(">ii", n, pos)
        commands += 1
        i += n
        start = i
    if commands >= 65536:
        raise ValueError("Too many commands")
    if start < len(new):
        yield struct.pack(">i", start-len(new)) + new[start:]


def create(base, target, source, build):
    if not 0 < source < build or max(len(base), len(target)) > 1048576:
        raise ValueError("Expected increasing build codes and compact APKs")
    with zipfile.ZipFile(io.BytesIO(base)) as apk:
        old = apk.read("classes.dex")
    with zipfile.ZipFile(io.BytesIO(target)) as apk:
        entry = apk.getinfo("classes.dex")
        new = apk.read(entry)
    if max(len(old), len(new)) > 2097152:
        raise ValueError("DEX too large")
    head = entry.header_offset + 30 + sum(struct.unpack_from("<HH", target, entry.header_offset+26))
    end = head + entry.compress_size
    compressor = zlib.compressobj(6, zlib.DEFLATED, -15)
    if compressor.compress(new) + compressor.flush() != target[head:end]:
        raise ValueError("Use the compact release build for the target")
    header = struct.pack(">4sii32siii", b"LDP1", source, build, hashlib.sha256(base).digest(),
                         head, entry.compress_size, len(new))
    return gzip.compress(header + target[:head] + b"".join(delta(old, new)) + target[end:], mtime=0)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=int)
    parser.add_argument("base", type=Path)
    parser.add_argument("build", type=int)
    parser.add_argument("target", type=Path)
    args = parser.parse_args()
    target = args.target.read_bytes()
    patch = create(args.base.read_bytes(), target, args.source, args.build)
    if len(patch) >= len(target):
        raise SystemExit("Skip patch. The full APK is smaller or equal.")
    out = Path(f"Lunera-Lite-{args.source}-{args.build}.ldp")
    out.write_bytes(patch)
    print(out, len(patch), "bytes vs", len(target), "bytes", hashlib.sha256(patch).hexdigest())
