package com.samuel.filemanager;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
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
    private EditText searchInput;
    private String filterText = "";
    private DocumentFile currentFolder;
    private DocumentFile pendingItem;
    private String pendingOperation;
    private boolean showRootAfterPermission;
    private final ShizukuAccess shizuku = new ShizukuAccess();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(12));
        page.setBackgroundColor(Color.rgb(10, 16, 29));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView logo = new TextView(this);
        logo.setText("FM");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(17);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(0xFF2563EB, 18));
        header.addView(logo, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(dp(12), 0, 0, 0);
        TextView title = label("File Manager", 23, Color.WHITE, true);
        TextView subtitle = label("SEUS ARQUIVOS, EM UM SÓ LUGAR", 10, 0xFF94A3B8, true);
        brand.addView(title); brand.addView(subtitle);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView menu = label("⋮", 27, Color.WHITE, true);
        menu.setGravity(Gravity.CENTER);
        menu.setOnClickListener(v -> showToolsMenu());
        header.addView(menu, new LinearLayout.LayoutParams(dp(42), dp(48)));
        page.addView(header);

        TextView welcome = label("Gerencie seus arquivos", 18, Color.WHITE, true);
        welcome.setPadding(0, dp(24), 0, dp(4));
        page.addView(welcome);
        TextView hint = label("Navegue, organize e visualize seus arquivos.", 13, 0xFF94A3B8, false);
        page.addView(hint);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setHintTextColor(0xFF94A3B8);
        searchInput.setHint("⌕   Buscar arquivos e pastas");
        searchInput.setTextSize(14);
        searchInput.setPadding(dp(16), 0, dp(16), 0);
        searchInput.setBackground(round(0xFF172235, 16));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(52));
        searchParams.topMargin = dp(20);
        page.addView(searchInput, searchParams);
        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) {
                filterText = s.toString().trim().toLowerCase(java.util.Locale.ROOT);
                if (currentFolder != null) showFolder(currentFolder);
            }
            public void afterTextChanged(android.text.Editable e) {}
        });

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(16), 0, dp(14));
        Button open = actionButton("＋  Abrir pasta", 0xFF2563EB);
        open.setOnClickListener(v -> openFolderPicker());
        actions.addView(open, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button newFolder = actionButton("Nova pasta", 0xFF1E293B);
        newFolder.setOnClickListener(v -> createFolder());
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, dp(48), 1);
        second.leftMargin = dp(10);
        actions.addView(newFolder, second);
        page.addView(actions);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        statusCard.setBackground(round(0xFF14243A, 14));
        TextView statusTitle = label("STATUS", 10, 0xFF60A5FA, true);
        statusCard.addView(statusTitle);
        status = label("Escolha uma pasta para começar.", 12, 0xFFE2E8F0, false);
        status.setPadding(0, dp(4), 0, 0);
        statusCard.addView(status);
        page.addView(statusCard);

        TextView section = label("ARQUIVOS E PASTAS", 11, 0xFF94A3B8, true);
        section.setPadding(2, dp(20), 0, dp(10));
        page.addView(section);

        listing = new LinearLayout(this);
        listing.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(listing);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(page);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button actionButton(String text, int color) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(13);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(round(color, 14));
        button.setPadding(dp(8), 0, dp(8), 0);
        return button;
    }

    private void showToolsMenu() {
        String[] options = {"Autorizar armazenamento completo", "Configurar instalação de APKs", "Verificar Sui / Shizuku", "Verificar SU (root)", "Detectar métodos de privilégio"};
        new AlertDialog.Builder(this).setTitle("Ferramentas").setItems(options, (dialog, which) -> {
            if (which == 0) requestAllFilesAccess();
            else if (which == 1) openUnknownSourcesSettings();
            else if (which == 2) checkShizuku();
            else if (which == 3) checkRoot();
            else inspectPrivilegeMethods();
        }).show();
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
        TextView path = label("📂  " + (folder.getName() == null ? "Armazenamento" : folder.getName()), 16, Color.WHITE, true);
        path.setPadding(dp(12), dp(14), dp(12), dp(14));
        path.setBackground(round(0xFF172235, 14));
        listing.addView(path);
        int shown = 0;
        for (DocumentFile item : folder.listFiles()) {
            String name = item.getName() == null ? "(sem nome)" : item.getName();
            if (!filterText.isEmpty() && !name.toLowerCase(java.util.Locale.ROOT).contains(filterText)) continue;
            shown++;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(10), dp(10));
            row.setBackground(round(0xFF111C2E, 13));
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(66));
            rowParams.topMargin = dp(7);
            TextView icon = label(item.isDirectory() ? "📁" : "📄", 23, Color.WHITE, false);
            icon.setGravity(Gravity.CENTER);
            row.addView(icon, new LinearLayout.LayoutParams(dp(42), -1));
            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            details.setGravity(Gravity.CENTER_VERTICAL);
            TextView filename = label(name, 14, 0xFFF1F5F9, true);
            filename.setMaxLines(1);
            filename.setEllipsize(android.text.TextUtils.TruncateAt.END);
            String detail = item.isDirectory() ? "Pasta" : NativeBridge.formatBytes(item.length());
            TextView metadata = label(detail, 11, 0xFF94A3B8, false);
            details.addView(filename);
            details.addView(metadata);
            row.addView(details, new LinearLayout.LayoutParams(0, -1, 1));
            TextView more = label("⋮", 22, 0xFF94A3B8, true);
            more.setGravity(Gravity.CENTER);
            row.addView(more, new LinearLayout.LayoutParams(dp(32), -1));
            row.setOnClickListener(v -> {
                if (item.isDirectory()) {
                    showFolder(item);
                    status.setText("Pasta aberta: " + name);
                } else {
                    Intent view = new Intent(this, FileViewerActivity.class);
                    view.setDataAndType(item.getUri(), getContentResolver().getType(item.getUri()));
                    view.putExtra("display_name", name);
                    view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(view);
                }
            });
            row.setOnLongClickListener(v -> { showItemActions(item); return true; });
            more.setOnClickListener(v -> showItemActions(item));
            listing.addView(row, rowParams);
        }
        if (shown == 0) {
            TextView empty = label(filterText.isEmpty() ? "Esta pasta está vazia." : "Nenhum arquivo corresponde à busca.", 13, 0xFF94A3B8, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(28), dp(12), dp(28));
            listing.addView(empty);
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
