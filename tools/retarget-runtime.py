#!/usr/bin/env python3
"""Rewrites the app id baked into Pocket Foundry's runtime (paths like /data/data/dev.pocketfoundry/files/usr).

The old and new ids must have the same length, so every file keeps its size and no offset moves.
Usage: retarget-runtime.py <assets dir> <old id> <new id>
Handles assets/runtime.tar.xz, assets/drivers/*.tar.xz and assets/runtime.prefix.
"""
import io, pathlib, sys, tarfile

assets, old, new = pathlib.Path(sys.argv[1]), sys.argv[2].encode(), sys.argv[3].encode()
if len(old) != len(new):
    sys.exit(f"ids must have the same length ({len(old)} vs {len(new)})")

def retarget_tar(path: pathlib.Path) -> int:
    changed = 0
    out = io.BytesIO()
    with tarfile.open(path, "r:xz") as src, tarfile.open(fileobj=out, mode="w:xz", format=tarfile.GNU_FORMAT) as dst:
        for m in src:
            if m.isreg():
                data = src.extractfile(m).read()
                if old in data:
                    data = data.replace(old, new)
                    changed += 1
                m.size = len(data)
                dst.addfile(m, io.BytesIO(data))
            else:
                if m.linkname and old in m.linkname.encode():
                    m.linkname = m.linkname.replace(old.decode(), new.decode())
                    changed += 1
                dst.addfile(m)
    path.write_bytes(out.getvalue())
    return changed

for t in [assets / "runtime.tar.xz", *sorted((assets / "drivers").glob("*.tar.xz"))]:
    if t.exists():
        print(f"{t.name}: {retarget_tar(t)} entries changed")
prefix = assets / "runtime.prefix"
if prefix.exists():
    prefix.write_bytes(prefix.read_bytes().replace(old, new))
    print("runtime.prefix:", prefix.read_text().strip())
