#!/usr/bin/env python3
"""Verify the universal APK contains native code and the C++ runtime for every ABI."""
import sys
import zipfile

APK = sys.argv[1] if len(sys.argv) > 1 else "app/build/outputs/apk/debug/app-debug.apk"
ABIS = ("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
LIBRARIES = ("libfilemanager_native.so", "libc++_shared.so")

with zipfile.ZipFile(APK) as apk:
    entries = set(apk.namelist())
    missing = [
        f"lib/{abi}/{library}"
        for abi in ABIS
        for library in LIBRARIES
        if f"lib/{abi}/{library}" not in entries
    ]
    if missing:
        raise SystemExit("Missing native libraries: " + ", ".join(missing))
    print("Universal APK contains the JNI library and C++ runtime for all four ABIs.")
