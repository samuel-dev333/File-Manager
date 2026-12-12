package com.samuel.filemanager;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class FileViewerActivity extends Activity {
    private MediaPlayer audioPlayer;
    private boolean audioPrepared = false;
    private boolean audioPlayRequested = false;
    private VideoView videoView;
    private ParcelFileDescriptor pdfDescriptor;
    private PdfRenderer pdfRenderer;
    private int pdfPage = 0;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Uri uri = getIntent().getData();
        String name = getIntent().getStringExtra("display_name");
        if (uri == null) { finish(); return; }
        String mime = getContentResolver().getType(uri);
        String lower = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (mime == null) mime = guessMime(lower);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(12, 12, 12, 12);
        TextView title = new TextView(this);
        title.setText(name == null ? "Visualizador" : name);
        title.setTextSize(18);
        root.addView(title);
        try {
            if (mime != null && mime.startsWith("image/")) {
                ImageView image = new ImageView(this);
                image.setAdjustViewBounds(true);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                Bitmap bitmap = decodeSampledBitmap(uri);
                if (bitmap == null) throw new IllegalArgumentException("Imagem não reconhecida.");
                image.setImageBitmap(bitmap);
                root.addView(image, new LinearLayout.LayoutParams(-1, 0, 1f));
            } else if (mime != null && mime.startsWith("video/")) {
                videoView = new VideoView(this);
                videoView.setVideoURI(uri);
                root.addView(videoView, new LinearLayout.LayoutParams(-1, 0, 1f));
                Button play = new Button(this); play.setText("Reproduzir");
                play.setOnClickListener(v -> videoView.start()); root.addView(play);
                Button pause = new Button(this); pause.setText("Pausar");
                pause.setOnClickListener(v -> videoView.pause()); root.addView(pause);
            } else if (mime != null && mime.startsWith("audio/")) {
                audioPlayer = new MediaPlayer();
                audioPlayer.setDataSource(this, uri);
                Button play = new Button(this); play.setText("Reproduzir áudio");
                play.setOnClickListener(v -> {
                    audioPlayRequested = true;
                    if (audioPlayer != null && audioPrepared && !audioPlayer.isPlaying()) {
                        try { audioPlayer.start(); } catch (IllegalStateException ignored) {}
                    }
                });
                Button pause = new Button(this); pause.setText("Pausar");
                pause.setOnClickListener(v -> {
                    audioPlayRequested = false;
                    if (audioPlayer != null && audioPrepared && audioPlayer.isPlaying()) audioPlayer.pause();
                });
                audioPlayer.setOnPreparedListener(mp -> {
                    audioPrepared = true;
                    if (audioPlayRequested) mp.start();
                });
                audioPlayer.setOnErrorListener((mp, what, extra) -> {
                    audioPrepared = false;
                    return false;
                });
                audioPlayer.prepareAsync();
                root.addView(play); root.addView(pause);
                TextView note = new TextView(this);
                note.setText("A reprodução começa quando o arquivo estiver preparado.");
                root.addView(note);
            } else if ("application/pdf".equals(mime) || lower.endsWith(".pdf")) {
                pdfDescriptor = getContentResolver().openFileDescriptor(uri, "r");
                pdfRenderer = new PdfRenderer(pdfDescriptor);
                showPdfPage(root, 0);
                Button next = new Button(this); next.setText("Próxima página");
                next.setOnClickListener(v -> showPdfPage(root,
                        Math.min(pdfPage + 1, pdfRenderer.getPageCount() - 1)));
                root.addView(next);
            } else if (isSupportedArchive(lower)) {
                File archiveFile = cacheArchive(uri, lower);
                TextView archiveInfo = new TextView(this);
                StringBuilder entries = new StringBuilder("Conteúdo do arquivo:\n");
                for (String entry : ArchiveManager.list(archiveFile)) entries.append(entry).append('\n');
                archiveInfo.setText(entries.toString());
                ScrollView archiveScroll = new ScrollView(this);
                archiveScroll.addView(archiveInfo);
                root.addView(archiveScroll, new LinearLayout.LayoutParams(-1, 0, 1f));
                Button extract = new Button(this);
                extract.setText("Extrair para armazenamento temporário do app");
                extract.setOnClickListener(v -> extractArchive(archiveFile));
                root.addView(extract);
            } else if (isText(mime, lower)) {
                EditText content = new EditText(this);
                content.setGravity(android.view.Gravity.TOP);
                content.setTextSize(14);
                final int maxTextChars = 500000;
                boolean truncated;
                try (InputStream in = getContentResolver().openInputStream(uri);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in,
                             java.nio.charset.StandardCharsets.UTF_8))) {
                    StringBuilder value = new StringBuilder();
                    char[] buffer = new char[8192];
                    int read;
                    while (value.length() <= maxTextChars
                            && (read = reader.read(buffer, 0,
                            Math.min(buffer.length, maxTextChars + 1 - value.length()))) != -1) {
                        value.append(buffer, 0, read);
                    }
                    truncated = value.length() > maxTextChars;
                    if (truncated) value.setLength(maxTextChars);
                    content.setText(value.toString());
                }
                if (truncated) {
                    content.setEnabled(false);
                    TextView warning = new TextView(this);
                    warning.setText("Arquivo maior que 500.000 caracteres. Exibição parcial em modo somente leitura; salvar foi desativado para evitar perda de conteúdo.");
                    root.addView(warning);
                }
                ScrollView scroll = new ScrollView(this); scroll.addView(content);
                root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
                Button save = new Button(this); save.setText("Salvar alterações");
                save.setEnabled(!truncated);
                save.setOnClickListener(v -> {
                    try (java.io.OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                        if (out == null) throw new IllegalStateException("O provedor não permite gravação.");
                        out.write(content.getText().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        new android.app.AlertDialog.Builder(this).setMessage("Arquivo salvo.")
                                .setPositiveButton("OK", null).show();
                    } catch (Exception error) {
                        new android.app.AlertDialog.Builder(this).setTitle("Não foi possível salvar")
                                .setMessage(error.getMessage()).setPositiveButton("OK", null).show();
                    }
                });
                root.addView(save);
            } else {
                TextView unsupported = new TextView(this);
                FileTypeRegistry.Info info = FileTypeRegistry.lookup(lower);
                if (info == null) unsupported.setText("Formato não identificado. Tipo MIME: " + mime);
                else unsupported.setText("Formato reconhecido\nCategoria: " + info.category
                        + "\nSuporte: " + info.capability
                        + "\nVisualizador/decodificador específico ainda não integrado.");
                root.addView(unsupported);
            }
        } catch (Exception e) {
            TextView error = new TextView(this);
            error.setText("Não foi possível abrir: " + e.getMessage());
            root.addView(error);
        }
        setContentView(root);
    }

    private void showPdfPage(LinearLayout root, int index) {
        if (pdfRenderer == null || pdfRenderer.getPageCount() == 0) return;
        try (PdfRenderer.Page page = pdfRenderer.openPage(index)) {
            Bitmap bitmap = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap); image.setAdjustViewBounds(true);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (root.getChildCount() > 1) root.removeViewAt(1);
            root.addView(image, 1, new LinearLayout.LayoutParams(-1, 0, 1f));
            pdfPage = index;
        } catch (Exception ignored) {}
    }

    private Bitmap decodeSampledBitmap(Uri uri) throws Exception {
        android.util.DisplayMetrics metrics = getResources().getDisplayMetrics();
        int targetWidth = Math.max(1, metrics.widthPixels);
        int targetHeight = Math.max(1, metrics.heightPixels);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Não foi possível abrir a imagem.");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
            throw new IllegalArgumentException("Imagem não reconhecida.");
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= targetWidth
                && bounds.outHeight / (sample * 2) >= targetHeight
                && sample <= (1 << 14)) sample *= 2;
        BitmapFactory.Options decode = new BitmapFactory.Options();
        decode.inSampleSize = sample;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Não foi possível reabrir a imagem.");
            return BitmapFactory.decodeStream(in, null, decode);
        }
    }

    private boolean isSupportedArchive(String name) {
        return name.endsWith(".zip") || name.endsWith(".7z") || name.endsWith(".tar")
                || name.endsWith(".tgz") || name.endsWith(".tar.gz")
                || name.endsWith(".tar.bz2") || name.endsWith(".tbz2")
                || name.endsWith(".tar.xz") || name.endsWith(".txz")
                || name.endsWith(".jar") || name.endsWith(".mcpack")
                || name.endsWith(".mcpakc") || name.endsWith(".mcaddon")
                || name.endsWith(".mcworld") || name.endsWith(".mctemplate");
    }

    private File cacheArchive(Uri uri, String name) throws Exception {
        File file = new File(getCacheDir(), "archive_" + System.currentTimeMillis() + "_" + name);
        long total = 0;
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(file)) {
            if (in == null) throw new IllegalStateException("Não foi possível abrir o arquivo compactado.");
            byte[] buffer = new byte[8192]; int read;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > 512L * 1024L * 1024L)
                    throw new IllegalStateException("Arquivo compactado excede o limite de cache de 512 MB.");
                out.write(buffer, 0, read);
            }
        } catch (Exception error) {
            if (file.exists()) file.delete();
            throw error;
        }
        return file;
    }

    private void extractArchive(File archive) {
        try {
            File destination = new File(getCacheDir(), "extracted_" + System.currentTimeMillis());
            ArchiveManager.extract(archive, destination);
            new android.app.AlertDialog.Builder(this).setTitle("Extração concluída")
                    .setMessage("Extraído no armazenamento temporário privado do aplicativo.")
                    .setPositiveButton("OK", null).show();
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this).setTitle("Falha ao extrair")
                    .setMessage(e.getMessage()).setPositiveButton("OK", null).show();
        }
    }

    private void extractZip(Uri uri) {
        try {
            File destination = new File(getCacheDir(), "extracted_" + System.currentTimeMillis());
            if (!destination.mkdirs()) throw new IllegalStateException("Não foi possível criar a pasta temporária.");
            long totalBytes = 0;
            int entries = 0;
            try (ZipInputStream zip = new ZipInputStream(getContentResolver().openInputStream(uri))) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if (++entries > 10000) throw new IllegalStateException("Limite de arquivos excedido.");
                    File output = new File(destination, entry.getName());
                    String rootPath = destination.getCanonicalPath() + File.separator;
                    if (!output.getCanonicalPath().startsWith(rootPath))
                        throw new SecurityException("Caminho inválido dentro do ZIP.");
                    if (entry.isDirectory()) {
                        output.mkdirs();
                    } else {
                        File parent = output.getParentFile();
                        if (parent != null) parent.mkdirs();
                        try (FileOutputStream out = new FileOutputStream(output)) {
                            byte[] buffer = new byte[8192];
                            int read;
                            while ((read = zip.read(buffer)) != -1) {
                                totalBytes += read;
                                if (totalBytes > 512L * 1024L * 1024L)
                                    throw new IllegalStateException("Limite de extração temporária de 512 MB excedido.");
                                out.write(buffer, 0, read);
                            }
                        }
                    }
                    zip.closeEntry();
                }
            }
            new android.app.AlertDialog.Builder(this).setTitle("Extração concluída")
                    .setMessage("Arquivos extraídos para a pasta temporária privada do File Manager.")
                    .setPositiveButton("OK", null).show();
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this).setTitle("Falha ao extrair ZIP")
                    .setMessage(e.getMessage()).setPositiveButton("OK", null).show();
        }
    }

    private boolean isText(String mime, String name) {
        return (mime != null && (mime.startsWith("text/") || mime.equals("application/json")
                || mime.equals("application/xml"))) || name.endsWith(".txt")
                || name.endsWith(".json") || name.endsWith(".xml")
                || name.endsWith(".csv") || name.endsWith(".log");
    }

    private String guessMime(String n) {
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".gif")) return "image/gif";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".bmp")) return "image/bmp";
        if (n.endsWith(".tif") || n.endsWith(".tiff")) return "image/tiff";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".ogg") || n.endsWith(".opus")) return "audio/ogg";
        if (n.endsWith(".flac")) return "audio/flac";
        if (n.endsWith(".aac")) return "audio/aac";
        if (n.endsWith(".m4a")) return "audio/mp4";
        if (n.endsWith(".mp4") || n.endsWith(".m4v")) return "video/mp4";
        if (n.endsWith(".webm")) return "video/webm";
        if (n.endsWith(".3gp")) return "video/3gpp";
        if (n.endsWith(".avi")) return "video/avi";
        if (n.endsWith(".mov")) return "video/quicktime";
        if (n.endsWith(".mkv")) return "video/x-matroska";
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".jar") || n.endsWith(".mcpack") || n.endsWith(".mcpakc")
                || n.endsWith(".mcaddon") || n.endsWith(".mcworld")
                || n.endsWith(".mctemplate")) return "application/zip";
        FileTypeRegistry.Info info = FileTypeRegistry.lookup(n);
        return info == null ? null : info.mime;
    }

    @Override protected void onDestroy() {
        if (audioPlayer != null) { audioPlayer.release(); audioPlayer = null; }
        if (videoView != null) videoView.stopPlayback();
        if (pdfRenderer != null) pdfRenderer.close();
        if (pdfDescriptor != null) try { pdfDescriptor.close(); } catch (Exception ignored) {}
        super.onDestroy();
    }
}