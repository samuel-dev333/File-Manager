package com.samuel.filemanager;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.compressors.CompressorInputStream;
import org.apache.commons.compress.compressors.CompressorStreamFactory;

final class ArchiveManager {
    private static final int MAX_ENTRIES = 10000;
    private static final long MAX_BYTES = 512L * 1024L * 1024L;
    private ArchiveManager() {}

    static List<String> list(File archive) throws Exception {
        List<String> names = new ArrayList<>();
        String name = archive.getName().toLowerCase(Locale.ROOT);
        if (name.endsWith(".7z")) {
            try (SevenZFile seven = SevenZFile.builder().setFile(archive).get()) {
                SevenZArchiveEntry entry;
                while ((entry = seven.getNextEntry()) != null) {
                    if (names.size() >= MAX_ENTRIES) break;
                    names.add((entry.isDirectory() ? "[PASTA] " : "[ARQUIVO] ") + entry.getName());
                }
            }
            return names;
        }
        try (ArchiveInputStream<?> input = openArchive(archive)) {
            ArchiveEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                if (names.size() >= MAX_ENTRIES) break;
                names.add((entry.isDirectory() ? "[PASTA] " : "[ARQUIVO] ") + entry.getName());
            }
        }
        return names;
    }

    static void extract(File archive, File destination) throws Exception {
        if (!destination.exists() && !destination.mkdirs())
            throw new IllegalStateException("Não foi possível criar a pasta de destino.");
        String root = destination.getCanonicalPath() + File.separator;
        String name = archive.getName().toLowerCase(Locale.ROOT);
        long[] total = {0};
        int[] count = {0};
        if (name.endsWith(".7z")) {
            try (SevenZFile seven = SevenZFile.builder().setFile(archive).get()) {
                SevenZArchiveEntry entry;
                byte[] buffer = new byte[8192];
                while ((entry = seven.getNextEntry()) != null) {
                    if (++count[0] > MAX_ENTRIES) throw new IllegalStateException("Limite de arquivos excedido.");
                    File out = safeTarget(destination, root, entry.getName());
                    if (entry.isDirectory()) { out.mkdirs(); continue; }
                    File parent = out.getParentFile(); if (parent != null) parent.mkdirs();
                    try (FileOutputStream stream = new FileOutputStream(out)) {
                        int read;
                        while ((read = seven.read(buffer)) != -1) {
                            total[0] += read; enforceLimit(total[0]);
                            stream.write(buffer, 0, read);
                        }
                    }
                }
            }
            return;
        }
        try (ArchiveInputStream<?> input = openArchive(archive)) {
            ArchiveEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = input.getNextEntry()) != null) {
                if (++count[0] > MAX_ENTRIES) throw new IllegalStateException("Limite de arquivos excedido.");
                File out = safeTarget(destination, root, entry.getName());
                if (entry.isDirectory()) { out.mkdirs(); continue; }
                File parent = out.getParentFile(); if (parent != null) parent.mkdirs();
                try (FileOutputStream stream = new FileOutputStream(out)) {
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        total[0] += read; enforceLimit(total[0]);
                        stream.write(buffer, 0, read);
                    }
                }
            }
        }
    }

    private static ArchiveInputStream<?> openArchive(File file) throws Exception {
        InputStream raw = new BufferedInputStream(new FileInputStream(file));
        String name = file.getName().toLowerCase(Locale.ROOT);
        if (name.endsWith(".tgz") || name.endsWith(".tar.gz")
                || name.endsWith(".tar.bz2") || name.endsWith(".tbz2")
                || name.endsWith(".tar.xz") || name.endsWith(".txz")) {
            CompressorInputStream compressed = new CompressorStreamFactory()
                    .createCompressorInputStream(raw);
            return new ArchiveStreamFactory().createArchiveInputStream(compressed);
        }
        return new ArchiveStreamFactory().createArchiveInputStream(raw);
    }

    private static File safeTarget(File destination, String root, String entry) throws Exception {
        File out = new File(destination, entry);
        if (!out.getCanonicalPath().startsWith(root))
            throw new SecurityException("Caminho inválido dentro do arquivo compactado.");
        return out;
    }

    private static void enforceLimit(long bytes) {
        if (bytes > MAX_BYTES) throw new IllegalStateException("Limite de extração de 512 MB excedido.");
    }
}