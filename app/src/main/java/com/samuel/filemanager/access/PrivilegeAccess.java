package com.samuel.filemanager.access;

import android.content.Context;
import android.content.pm.PackageManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** Detects installed managers and verifies SU only after an explicit user action. */
public final class PrivilegeAccess {
    public static final class Report {
        public final boolean rootGranted;
        public final List<String> managers;
        public Report(boolean rootGranted, List<String> managers) {
            this.rootGranted = rootGranted;
            this.managers = managers;
        }
    }

    public Report inspectAfterUserAction(Context context) {
        List<String> found = new ArrayList<>();
        PackageManager pm = context.getPackageManager();
        addIfInstalled(pm, found, "com.topjohnwu.magisk", "Magisk");
        addIfInstalled(pm, found, "me.weishu.kernelsu", "KernelSU");
        addIfInstalled(pm, found, "me.bmax.apatch", "APatch");
        addIfInstalled(pm, found, "me.bmax.apatch.pro", "APatch");
        return new Report(checkSuIdentity(), found);
    }

    private static void addIfInstalled(PackageManager pm, List<String> found,
                                       String packageName, String label) {
        try {
            pm.getPackageInfo(packageName, 0);
            if (!found.contains(label)) found.add(label);
        } catch (PackageManager.NameNotFoundException ignored) {
            // Manager package is not visible or not installed.
        }
    }

    private static boolean checkSuIdentity() {
        Process process = null;
        try {
            process = new ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) output.append(line);
            }
            int exit = process.waitFor();
            return exit == 0 && output.toString().contains("uid=0");
        } catch (Exception ignored) {
            if (process != null) process.destroy();
            return false;
        }
    }
}