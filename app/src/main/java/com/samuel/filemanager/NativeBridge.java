package com.samuel.filemanager;

public final class NativeBridge {
    static {
        System.loadLibrary("filemanager_native");
    }

    private NativeBridge() {}

    public static native String formatBytes(long bytes);
}
