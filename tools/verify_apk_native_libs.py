#!/usr/bin/env python3
"""Fail if the universal APK omits the native library for a configured ABI."""
import sys
import zipfile

APK = sys.argv[1] if len(sys.argv) > 1 else "app/build/outputs/apk/debug/app-debug.apk"
ABIS = ("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
LIBRARY = "libfilemanager_native.so"

with zipfile.ZipFile(APK) as apk:
    entries = set(apk.namelist())
    missing = [f"lib/{abi}/{LIBRARY}" for abi in ABIS
               if f"lib/{abi}/{LIBRARY}" not in entries]
    if missing:
        raise SystemExit("Missing native libraries: " + ", ".join(missing))
    print("Universal APK contains native library for all four ABIs.")
