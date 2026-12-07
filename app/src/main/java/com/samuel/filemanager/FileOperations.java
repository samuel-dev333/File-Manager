package com.samuel.filemanager;

import android.content.ContentResolver;
import android.net.Uri;
import android.provider.DocumentsContract;
import androidx.documentfile.provider.DocumentFile;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class FileOperations {
    private FileOperations() {}

    static void copy(DocumentFile source, DocumentFile destination, ContentResolver resolver)
            throws Exception {
        if (!destination.isDirectory() || !destination.canWrite())
            throw new IllegalStateException("A pasta de destino não permite gravação.");
        if (source.isDirectory() && isSameOrInside(source, destination))
            throw new IllegalArgumentException("Não é possível copiar uma pasta para dentro dela mesma.");
        String name = source.getName() == null ? "arquivo" : source.getName();
        if (source.isDirectory()) {
            DocumentFile newDirectory = destination.createDirectory(name);
            if (newDirectory == null) throw new IllegalStateException("Não foi possível criar a pasta.");
            for (DocumentFile child : source.listFiles()) copy(child, newDirectory, resolver);
            return;
        }
        String mime = source.getType() == null ? "application/octet-stream" : source.getType();
        DocumentFile output = destination.createFile(mime, name);
        if (output == null) throw new IllegalStateException("Não foi possível criar o arquivo.");
        try (InputStream in = resolver.openInputStream(source.getUri());
             OutputStream out = resolver.openOutputStream(output.getUri(), "w")) {
            if (in == null || out == null) throw new IllegalStateException("Não foi possível abrir os arquivos.");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
    }

    static void move(DocumentFile source, DocumentFile destination, ContentResolver resolver)
            throws Exception {
        DocumentFile parent = source.getParentFile();
        if (parent != null && parent.getUri().equals(destination.getUri()))
            throw new IllegalArgumentException("O item já está nesta pasta.");
        copy(source, destination, resolver);
        if (!source.delete())
            throw new IllegalStateException("A cópia foi criada, mas o original não pôde ser excluído.");
    }

    private static boolean isSameOrInside(DocumentFile source, DocumentFile destination) {
        try {
            String sourceId = DocumentsContract.getDocumentId(source.getUri());
            String destinationId = DocumentsContract.getDocumentId(destination.getUri());
            return destinationId.equals(sourceId) || destinationId.startsWith(sourceId + "/");
        } catch (Exception ignored) {
            String sourceUri = source.getUri().toString();
            String destinationUri = destination.getUri().toString();
            return destinationUri.equals(sourceUri) || destinationUri.startsWith(sourceUri + "%2F");
        }
    }

    static void rename(DocumentFile source, String newName) {
        if (newName == null || newName.trim().isEmpty() || newName.contains("/") || newName.contains("\\"))
            throw new IllegalArgumentException("Nome inválido.");
        if (!source.renameTo(newName.trim()))
            throw new IllegalStateException("O Android não permitiu renomear este item.");
    }

    static void delete(DocumentFile source) {
        if (!source.delete()) throw new IllegalStateException("O Android não permitiu excluir este item.");
    }

    static Uri createZip(DocumentFile source, DocumentFile parent, ContentResolver resolver)
            throws Exception {
        String name = source.getName() == null ? "arquivo" : source.getName();
        String zipName = name + ".zip";
        DocumentFile zip = parent.createFile("application/zip", zipName);
        if (zip == null) throw new IllegalStateException("Não foi possível criar o ZIP.");
        try (OutputStream raw = resolver.openOutputStream(zip.getUri(), "w");
             ZipOutputStream output = new ZipOutputStream(raw)) {
            addToZip(source, "", output, resolver);
        } catch (Exception e) {
            zip.delete();
            throw e;
        }
        return zip.getUri();
    }

    private static void addToZip(DocumentFile item, String prefix, ZipOutputStream output,
                                 ContentResolver resolver) throws Exception {
        String name = item.getName() == null ? "item" : item.getName();
        String path = prefix.isEmpty() ? name : prefix + "/" + name;
        if (item.isDirectory()) {
            output.putNextEntry(new ZipEntry(path + "/"));
            output.closeEntry();
            for (DocumentFile child : item.listFiles()) addToZip(child, path, output, resolver);
            return;
        }
        output.putNextEntry(new ZipEntry(path));
        try (InputStream in = resolver.openInputStream(item.getUri())) {
            if (in == null) throw new IllegalStateException("Não foi possível ler " + name);
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) output.write(buffer, 0, read);
        }
        output.closeEntry();
    }
}