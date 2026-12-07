package com.samuel.filemanager;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.documentfile.provider.DocumentFile;
import com.samuel.filemanager.access.RootAccess;
import com.samuel.filemanager.access.PrivilegeAccess;
import com.samuel.filemanager.access.ShizukuAccess;
import com.samuel.filemanager.access.StorageAccess;

public final class MainActivity extends Activity {
    private static final int REQUEST_FOLDER = 1001;
    private static final int REQUEST_DESTINATION = 1002;
    private static final int REQUEST_LEGACY_STORAGE = 1003;
    private TextView status;
    private LinearLayout listing;
    private DocumentFile currentFolder;
    private DocumentFile pendingItem;
    private String pendingOperation;
    private boolean showRootAfterPermission;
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
        status.setText("Escolha uma pasta ou conceda acesso amplo ao armazenamento.");
        page.addView(status);

        Button open = new Button(this);
        open.setText("Abrir pasta (seletor Android)");
        open.setOnClickListener(v -> openFolderPicker());
        page.addView(open);

        Button storage = new Button(this);
        storage.setText("Autorizar armazenamento completo");
        storage.setOnClickListener(v -> requestAllFilesAccess());
        page.addView(storage);

        Button unknownSources = new Button(this);
        unknownSources.setText("Configurar instalação de APKs externos");
        unknownSources.setOnClickListener(v -> openUnknownSourcesSettings());
        page.addView(unknownSources);

        Button newFolder = new Button(this);
        newFolder.setText("Nova pasta nesta localização");
        newFolder.setOnClickListener(v -> createFolder());
        page.addView(newFolder);

        Button sui = new Button(this);
        sui.setText("Verificar Sui / Shizuku");
        sui.setOnClickListener(v -> checkShizuku());
        page.addView(sui);
        Button root = new Button(this);
        root.setText("Verificar SU (root)");
        root.setOnClickListener(v -> checkRoot());
        page.addView(root);

        Button privilege = new Button(this);
        privilege.setText("Detectar SU / Magisk / KernelSU / APatch / ADB");
        privilege.setOnClickListener(v -> inspectPrivilegeMethods());
        page.addView(privilege);

        listing = new LinearLayout(this);
        listing.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(listing);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(page);
    }

    @Override protected void onResume() {
        super.onResume();
        if (showRootAfterPermission && StorageAccess.hasAllFilesAccess(this)) {
            showRootAfterPermission = false;
            DocumentFile root = DocumentFile.fromFile(Environment.getExternalStorageDirectory());
            showFolder(root);
            status.setText("Acesso amplo autorizado. Algumas pastas protegidas pelo Android continuam restritas.");
        }
    }

    private void openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (getPackageManager().canRequestPackageInstalls()) {
                status.setText("Este aplicativo já está autorizado a solicitar instalações. Revise cada APK antes de instalar.");
                return;
            }
            Intent settings = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            try {
                startActivity(settings);
                status.setText("Ative a permissão somente se confiar na origem do APK.");
            } catch (Exception e) {
                status.setText("Não foi possível abrir a configuração de fontes externas.");
            }
        } else {
            status.setText("Nesta versão do Android, a opção de fontes desconhecidas fica nas configurações de segurança do sistema.");
            Intent settings = new Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS);
            try { startActivity(settings); }
            catch (Exception e) { status.setText("Abra Configurações > Segurança para localizar fontes desconhecidas."); }
        }
    }

    private void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (StorageAccess.hasAllFilesAccess(this)) {
                DocumentFile root = DocumentFile.fromFile(Environment.getExternalStorageDirectory());
                showFolder(root);
                status.setText("Acesso amplo já está autorizado.");
                return;
            }
            Intent settings = StorageAccess.allFilesAccessIntent(this);
            if (settings != null) {
                showRootAfterPermission = true;
                try {
                    startActivity(settings);
                } catch (Exception e) {
                    status.setText("Não foi possível abrir as configurações de acesso especial.");
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            status.setText("Android 10 usa armazenamento com escopo. Escolha uma pasta pelo seletor do Android.");
            openFolderPicker();
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[] {
                    "android.permission.READ_EXTERNAL_STORAGE",
                    "android.permission.WRITE_EXTERNAL_STORAGE"
            }, REQUEST_LEGACY_STORAGE);
        } else {
            showFolder(DocumentFile.fromFile(Environment.getExternalStorageDirectory()));
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_LEGACY_STORAGE) {
            if (results.length >= 2
                    && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
                    && results[1] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                showFolder(DocumentFile.fromFile(Environment.getExternalStorageDirectory()));
                status.setText("Permissão de armazenamento concedida.");
            } else {
                status.setText("Permissão não concedida. Use o seletor Android para escolher uma pasta.");
            }
        }
    }

    private void openFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_FOLDER);
    }

    private void chooseDestination() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_DESTINATION);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (requestCode == REQUEST_FOLDER) {
            getContentResolver().takePersistableUriPermission(uri, flags);
            DocumentFile folder = DocumentFile.fromTreeUri(this, uri);
            if (folder == null || !folder.isDirectory()) {
                status.setText("Não foi possível abrir esta pasta.");
                return;
            }
            showFolder(folder);
            status.setText("Pasta aberta. Toque para abrir; pressione e segure para gerenciar.");
        } else if (requestCode == REQUEST_DESTINATION && pendingItem != null) {
            getContentResolver().takePersistableUriPermission(uri, flags);
            DocumentFile destination = DocumentFile.fromTreeUri(this, uri);
            if (destination == null || !destination.isDirectory()) {
                status.setText("Destino inválido.");
                return;
            }
            try {
                if ("copy".equals(pendingOperation)) {
                    FileOperations.copy(pendingItem, destination, getContentResolver());
                    status.setText("Cópia concluída.");
                } else if ("move".equals(pendingOperation)) {
                    FileOperations.move(pendingItem, destination, getContentResolver());
                    status.setText("Movimentação concluída.");
                }
                if (currentFolder != null) showFolder(currentFolder);
            } catch (Exception e) {
                status.setText("Operação não concluída: " + e.getMessage());
            } finally {
                pendingItem = null;
                pendingOperation = null;
            }
        }
    }

    private void showFolder(DocumentFile folder) {
        currentFolder = folder;
        listing.removeAllViews();
        TextView heading = new TextView(this);
        heading.setText("Conteúdo de " + folder.getName());
        heading.setTextSize(18);
        listing.addView(heading);
        for (DocumentFile item : folder.listFiles()) {
            Button entry = new Button(this);
            String name = item.getName() == null ? "(sem nome)" : item.getName();
            String detail = item.isDirectory() ? "Pasta" : NativeBridge.formatBytes(item.length());
            entry.setText((item.isDirectory() ? "📁  " : "📄  ") + name + "  ·  " + detail);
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
            entry.setOnLongClickListener(v -> {
                showItemActions(item);
                return true;
            });
            listing.addView(entry);
        }
    }

    private void showItemActions(DocumentFile item) {
        String[] actions = {"Renomear", "Copiar para...", "Mover para...", "Criar ZIP", "Excluir"};
        new AlertDialog.Builder(this).setTitle(item.getName()).setItems(actions, (dialog, which) -> {
            if (which == 0) renameItem(item);
            else if (which == 1 || which == 2) {
                pendingItem = item;
                pendingOperation = which == 1 ? "copy" : "move";
                chooseDestination();
            } else if (which == 3) zipItem(item);
            else confirmDelete(item);
        }).show();
    }

    private void renameItem(DocumentFile item) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(item.getName());
        new AlertDialog.Builder(this).setTitle("Novo nome").setView(input)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Renomear", (d, w) -> {
                    try {
                        FileOperations.rename(item, input.getText().toString());
                        status.setText("Item renomeado.");
                        if (currentFolder != null) showFolder(currentFolder);
                    } catch (Exception e) { status.setText(e.getMessage()); }
                }).show();
    }

    private void confirmDelete(DocumentFile item) {
        new AlertDialog.Builder(this).setTitle("Excluir item?")
                .setMessage("Esta ação remove o item selecionado.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (d, w) -> {
                    try {
                        FileOperations.delete(item);
                        status.setText("Item excluído.");
                        if (currentFolder != null) showFolder(currentFolder);
                    } catch (Exception e) { status.setText(e.getMessage()); }
                }).show();
    }

    private void zipItem(DocumentFile item) {
        try {
            DocumentFile parent = item.getParentFile();
            if (parent == null) throw new IllegalStateException("A pasta de origem não foi identificada.");
            FileOperations.createZip(item, parent, getContentResolver());
            status.setText("Arquivo ZIP criado na pasta de origem.");
            showFolder(parent);
        } catch (Exception e) { status.setText("Falha ao criar ZIP: " + e.getMessage()); }
    }

    private void createFolder() {
        if (currentFolder == null || !currentFolder.isDirectory()) {
            status.setText("Abra uma pasta primeiro.");
            return;
        }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Nome da pasta");
        new AlertDialog.Builder(this).setTitle("Nova pasta").setView(input)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Criar", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty() && currentFolder.createDirectory(name) != null) {
                        status.setText("Pasta criada.");
                        showFolder(currentFolder);
                    } else status.setText("Não foi possível criar a pasta.");
                }).show();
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

    private void inspectPrivilegeMethods() {
        status.setText("Verificando gerenciadores e autorização SU...");
        new Thread(() -> {
            PrivilegeAccess.Report report =
                    new PrivilegeAccess().inspectAfterUserAction(this);
            StringBuilder message = new StringBuilder();
            message.append(report.rootGranted
                    ? "SU: acesso root confirmado. "
                    : "SU: não autorizado ou indisponível. ");
            message.append("Gerenciadores detectados: ");
            message.append(report.managers.isEmpty()
                    ? "nenhum identificado (a detecção por pacote pode ser limitada)."
                    : android.text.TextUtils.join(", ", report.managers) + ".");
            message.append(" ADB: conexão externa de depuração; o APK não consegue ativar nem conceder ADB sozinho.");
            runOnUiThread(() -> status.setText(message.toString()));
        }).start();
    }

    private void checkRoot() {
        status.setText(new RootAccess().checkWithUserAction()
                ? "SU respondeu e confirmou identidade root."
                : "SU indisponível ou autorização não concedida.");
    }
}
