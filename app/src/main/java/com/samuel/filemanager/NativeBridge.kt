package com.samuel.filemanager

object NativeBridge {
    init {
        System.loadLibrary("filemanager_native")
    }

    @JvmStatic
    external fun formatBytes(bytes: Long): String
}