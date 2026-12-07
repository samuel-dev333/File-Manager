package com.samuel.filemanager.api;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.provider.DocumentsContract;
import androidx.annotation.Nullable;
import androidx.documentfile.provider.DocumentFile;
import java.util.ArrayList;

/**
 * Narrow local IPC entry point. A client must already hold a SAF URI grant
 * for the exact tree or document it asks the File Manager to inspect.
 */
public final class LocalApiProvider extends ContentProvider {
    public static final String AUTHORITY_SUFFIX = ".api";
    public static final String METHOD_CAPABILITIES = "getCapabilities";
    public static final String METHOD_LIST_FILES = "listFiles";
    public static final String METHOD_GET_FILE = "getFile";
    public static final String KEY_URI = "uri";
    public static final String KEY_ITEMS = "items";
    public static final String KEY_ITEM = "item";
    public static final String KEY_ID = "id";
    public static final String KEY_NAME = "name";
    public static final String KEY_KIND = "kind";
    public static final String KEY_MIME_TYPE = "mimeType";
    public static final String KEY_SIZE_BYTES = "sizeBytes";
    public static final String KEY_MODIFIED_AT = "modifiedAt";

    @Override public boolean onCreate() { return getContext() != null; }

    @Nullable
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (extras == null) extras = Bundle.EMPTY;
        if (METHOD_CAPABILITIES.equals(method)) return capabilities();
        if (METHOD_LIST_FILES.equals(method)) return listFiles(extras.getString(KEY_URI));
        if (METHOD_GET_FILE.equals(method)) return getFile(extras.getString(KEY_URI));
        Bundle error = new Bundle();
        error.putString("error", "unsupported_operation");
        return error;
    }

    private Bundle capabilities() {
        Bundle result = new Bundle();
        result.putString("transport", "android-ipc");
        result.putStringArrayList("operations", new ArrayList<String>() {{
            add("capabilities");
            add("list");
            add("metadata");
        }});
        result.putStringArrayList("archiveFormats", new ArrayList<>());
        result.putString("privilege", "user-granted");
        result.putStringArrayList("limitations", new ArrayList<String>() {{
            add("O cliente precisa possuir uma concessão SAF válida para cada URI.");
            add("Operações de escrita, exclusão e compactação ainda não estão disponíveis neste IPC inicial.");
            add("Acesso root/Shizuku nunca é exposto por esta API.");
        }});
        return result;
    }

    private Bundle listFiles(String value) {
        Uri uri = parseUri(value);
        if (uri == null || !DocumentsContract.isTreeUri(uri)
                || !hasGrant(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)) {
            return error("permission_denied", "É necessária uma autorização SAF de leitura para esta pasta.");
        }
        try {
            DocumentFile directory = DocumentFile.fromTreeUri(getContext(), uri);
            if (directory == null || !directory.isDirectory()) {
                return error("not_a_directory", "A URI autorizada não representa uma pasta.");
            }
            ArrayList<Bundle> items = new ArrayList<>();
            for (DocumentFile child : directory.listFiles()) {
                items.add(metadata(child));
            }
            Bundle result = new Bundle();
            result.putParcelableArrayList(KEY_ITEMS, items);
            return result;
        } catch (SecurityException e) {
            return error("permission_denied", "O provedor SAF recusou o acesso a esta pasta.");
        } catch (RuntimeException e) {
            return error("provider_error", "Não foi possível consultar esta pasta.");
        }
    }

    private Bundle getFile(String value) {
        Uri uri = parseUri(value);
        if (uri == null || !hasGrant(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)) {
            return error("permission_denied", "É necessária uma autorização SAF de leitura para este item.");
        }
        try {
            DocumentFile file = DocumentFile.fromSingleUri(getContext(), uri);
            if (file == null || !file.exists()) {
                file = DocumentFile.fromTreeUri(getContext(), uri);
            }
            if (file == null || !file.exists()) return error("not_found", "Item não encontrado.");
            Bundle result = new Bundle();
            result.putParcelable(KEY_ITEM, metadata(file));
            return result;
        } catch (SecurityException e) {
            return error("permission_denied", "O provedor SAF recusou o acesso a este item.");
        } catch (RuntimeException e) {
            return error("provider_error", "Não foi possível consultar este item.");
        }
    }

    private Bundle metadata(DocumentFile file) {
        Bundle item = new Bundle();
        item.putString(KEY_ID, android.util.Base64.encodeToString(file.getUri().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING));
        item.putString(KEY_NAME, file.getName() == null ? "" : file.getName());
        item.putString(KEY_KIND, file.isDirectory() ? "directory" : "file");
        String mime = file.getType();
        if (mime != null) item.putString(KEY_MIME_TYPE, mime);
        if (file.isFile() && file.length() >= 0) item.putLong(KEY_SIZE_BYTES, file.length());
        if (file.lastModified() > 0) item.putLong(KEY_MODIFIED_AT, file.lastModified());
        return item;
    }

    private boolean hasGrant(Uri uri, int permission) {
        int pid = Binder.getCallingPid();
        int uid = Binder.getCallingUid();
        return getContext().checkUriPermission(uri, pid, uid, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private Uri parseUri(String value) {
        if (value == null || value.length() > 8192) return null;
        try {
            Uri direct = Uri.parse(value);
            if ("content".equals(direct.getScheme())) return direct;
            byte[] decoded = android.util.Base64.decode(value, android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING);
            Uri uri = Uri.parse(new String(decoded, java.nio.charset.StandardCharsets.UTF_8));
            return "content".equals(uri.getScheme()) ? uri : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private Bundle error(String code, String message) {
        Bundle result = new Bundle();
        result.putString("error", code);
        result.putString("message", message);
        return result;
    }

    @Nullable @Override public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) { throw new UnsupportedOperationException(); }
    @Nullable @Override public String getType(Uri uri) { return null; }
    @Nullable @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { throw new UnsupportedOperationException(); }
}
