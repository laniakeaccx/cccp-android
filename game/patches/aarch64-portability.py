#!/usr/bin/env python3
"""Source fixes needed to build CCCP for aarch64 Linux. Idempotent. Usage: aarch64-portability.py <cccp checkout>"""
import pathlib, sys

src = pathlib.Path(sys.argv[1])
X86 = "(defined(__x86_64__) || defined(__i386__))"
MARK = "CCCP-AARCH64"

def patch(path, edits):
    p = src / path
    t = p.read_text()
    if MARK in t:
        return
    for old, new in edits:
        assert t.count(old) == 1, f"{path}: expected exactly one match of {old!r}, found {t.count(old)}"
        t = t.replace(old, new)
    p.write_text(f"// {MARK}: x86-only CPUID code guarded for aarch64\n" + t)

# RTEError.cpp: <cpuid.h> and __cpuid() exist only on x86; they just print CPU vendor/model in the error report.
patch("Source/System/RTEError.cpp", [
    ("#elif defined(__linux__)\n#include <cpuid.h>\n#endif",
     f"#elif defined(__linux__) && {X86}\n#include <cpuid.h>\n#endif"),
    ("#if defined(_MSC_VER) || defined(__linux__)\n\tint vendorRegs[4] = {0};",
     f"#if defined(_MSC_VER) || (defined(__linux__) && {X86})\n\tint vendorRegs[4] = {{0}};"),
])
print("aarch64 portability patch applied")
