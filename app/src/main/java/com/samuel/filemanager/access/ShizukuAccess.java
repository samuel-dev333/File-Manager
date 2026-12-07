package com.samuel.filemanager.access;

import rikka.shizuku.Shizuku;

public final class ShizukuAccess {
    public enum State { NOT_RUNNING, PERMISSION_REQUIRED, AUTHORIZED }

    public State getState() {
        if (!Shizuku.pingBinder()) return State.NOT_RUNNING;
        return Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
                ? State.AUTHORIZED : State.PERMISSION_REQUIRED;
    }

    public void requestPermission(int requestCode) {
        if (Shizuku.pingBinder()
                && Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(requestCode);
        }
    }
}
