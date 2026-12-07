package com.samuel.filemanager.access;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public final class RootAccess {
    // Invoked only after an explicit user tap; performs identity verification only.
    public boolean checkWithUserAction() {
        Process process = null;
        try {
            process = new ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String output = reader.readLine();
                int exitCode = process.waitFor();
                return exitCode == 0 && output != null && output.contains("uid=0");
            }
        } catch (Exception ignored) {
            if (process != null) process.destroy();
            return false;
        }
    }
}
