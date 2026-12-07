package com.samuel.filemanager;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.documentfile.provider.DocumentFile;
import com.samuel.filemanager.access.RootAccess;
import com.samuel.filemanager.access.ShizukuAccess;

public final class MainActivity extends Activity {
    private static final int REQUEST_FOLDER = 1001;
    private TextView status;
    private LinearLayout listing;
    private final ShizukuAccess shizuku = new ShizukuAccess();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 24);
        TextView title = new TextView(this);
        title.setText("File Manager");
        title.setTextSize(26);
        page.addView(title);
        status = new TextView(this);
        status.setText("Escolha uma pasta para explorar e abrir arquivos.");
        page.addView(status);
        Button open = new Button(this);
        open.setText("Abrir pasta");
        open.setOnClickListener(v -> openFolderPicker());
        page.addView(open);
        Button sui = new Button(this);
        sui.setText("Verificar Sui / Shizuku");
        sui.setOnClickListener(v -> checkShizuku());
        page.addView(sui);
        Button root = new Button(this);
        root.setText("Verificar SU (root)");
        root.setOnClickListener(v -> checkRoot());
        page.addView(root);
        listing = new LinearLayout(this);
        listing.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(listing);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(page);
    }

    private void openFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_FOLDER);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_FOLDER || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        getContentResolver().takePersistableUriPermission(uri, flags);
        DocumentFile folder = DocumentFile.fromTreeUri(this, uri);
        if (folder == null || !folder.isDirectory()) {
            status.setText("Não foi possível abrir esta pasta.");
            return;
        }
        showFolder(folder);
        status.setText("Pasta aberta. Toque em um arquivo para visualizar.");
    }

    private void showFolder(DocumentFile folder) {
        listing.removeAllViews();
        TextView heading = new TextView(this);
        heading.setText("Conteúdo de " + folder.getName());
        heading.setTextSize(18);
        listing.addView(heading);
        for (DocumentFile item : folder.listFiles()) {
            Button entry = new Button(this);
            String name = item.getName() == null ? "(sem nome)" : item.getName();
            entry.setText((item.isDirectory() ? "📁  " : "📄  ") + name);
            entry.setOnClickListener(v -> {
                if (item.isDirectory()) {
                    showFolder(item);
                    status.setText("Pasta: " + name);
                } else {
                    Intent view = new Intent(this, FileViewerActivity.class);
                    view.setDataAndType(item.getUri(), getContentResolver().getType(item.getUri()));
                    view.putExtra("display_name", name);
                    view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(view);
                }
            });
            listing.addView(entry);
        }
    }

    private void checkShizuku() {
        ShizukuAccess.State current = shizuku.getState();
        if (current == ShizukuAccess.State.NOT_RUNNING) {
            status.setText("Sui/Shizuku não está ativo.");
        } else if (current == ShizukuAccess.State.PERMISSION_REQUIRED) {
            status.setText("Serviço detectado. Solicitando autorização.");
            shizuku.requestPermission(2001);
        } else {
            status.setText("Sui/Shizuku ativo e autorizado.");
        }
    }

    private void checkRoot() {
        status.setText(new RootAccess().checkWithUserAction()
                ? "SU respondeu e confirmou identidade root."
                : "SU indisponível ou autorização não concedida.");
    }
}