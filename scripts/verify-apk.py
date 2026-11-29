"""Require identical uncompressed entries in an unsigned build and its signed APK (v2+)."""
import hashlib
import sys
import zipfile

def contents(path):
    with zipfile.ZipFile(path) as apk:
        names = apk.namelist()
        if len(names) != len(set(names)):
            raise ValueError("Duplicate APK entries")
        return {name: hashlib.sha256(apk.read(name)).digest() for name in names}

reference, candidate = map(contents, sys.argv[1:])
different = [name for name in reference.keys() | candidate.keys()
             if reference.get(name) != candidate.get(name)]
if different:
    sys.exit("APK payload mismatch: " + ", ".join(sorted(different)))
print(f"Matched {len(reference)} APK entries")
