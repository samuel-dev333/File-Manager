#ifndef WINVER
#define WINVER 0x0A00
#endif
#ifndef _WIN32_WINNT
#define _WIN32_WINNT 0x0A00
#endif
#ifndef NTDDI_VERSION
#define NTDDI_VERSION 0x0A000006
#endif

#include <windows.h>
#include <shlobj.h>
#include <filesystem>
#include <vector>
#include <algorithm>
#include <string>

namespace fs = std::filesystem;

static HWND listBox = nullptr;
static HWND pathLabel = nullptr;
static fs::path currentPath = fs::current_path();
static std::vector<fs::path> listedItems;

enum : int {
    ID_CHOOSE = 1,
    ID_UP = 2,
    ID_NEW_FOLDER = 3,
    ID_COPY = 4,
    ID_MOVE = 5,
    ID_DELETE = 6,
    ID_LIST = 100
};

static bool browseForFolder(HWND owner, fs::path& result, const wchar_t* title) {
    BROWSEINFOW info{};
    info.hwndOwner = owner;
    info.lpszTitle = title;
    info.ulFlags = BIF_RETURNONLYFSDIRS | BIF_NEWDIALOGSTYLE;
    PIDLIST_ABSOLUTE selected = SHBrowseForFolderW(&info);
    if (!selected) return false;
    wchar_t path[MAX_PATH] = {};
    const bool ok = SHGetPathFromIDListW(selected, path) != FALSE;
    if (ok) result = fs::path(path);
    CoTaskMemFree(selected);
    return ok;
}

static bool isSameOrInside(const fs::path& candidate, const fs::path& parent) {
    std::error_code ec1, ec2;
    const fs::path childPath = fs::weakly_canonical(candidate, ec1);
    const fs::path parentPath = fs::weakly_canonical(parent, ec2);
    if (ec1 || ec2) return false;
    auto child = childPath.begin();
    auto base = parentPath.begin();
    while (base != parentPath.end() && child != childPath.end() && *base == *child) {
        ++base;
        ++child;
    }
    return base == parentPath.end();
}

static bool selectedPath(fs::path& result) {
    const LRESULT index = SendMessageW(listBox, LB_GETCURSEL, 0, 0);
    if (index == LB_ERR || static_cast<size_t>(index) >= listedItems.size()) return false;
    result = listedItems[static_cast<size_t>(index)];
    return true;
}

static void refreshList() {
    if (!listBox) return;
    SendMessageW(listBox, LB_RESETCONTENT, 0, 0);
    listedItems.clear();
    if (pathLabel) SetWindowTextW(pathLabel, currentPath.c_str());

    try {
        std::vector<fs::directory_entry> entries;
        for (const auto& item : fs::directory_iterator(currentPath)) entries.push_back(item);
        std::sort(entries.begin(), entries.end(), [](const auto& left, const auto& right) {
            std::error_code a, b;
            const bool leftDir = left.is_directory(a);
            const bool rightDir = right.is_directory(b);
            if (leftDir != rightDir) return leftDir;
            return left.path().filename().wstring() < right.path().filename().wstring();
        });
        for (const auto& item : entries) {
            std::error_code ec;
            const bool directory = item.is_directory(ec);
            const std::wstring label = (directory ? L"[PASTA] " : L"[ARQUIVO] ")
                    + item.path().filename().wstring();
            SendMessageW(listBox, LB_ADDSTRING, 0, reinterpret_cast<LPARAM>(label.c_str()));
            listedItems.push_back(item.path());
        }
    } catch (const std::exception&) {
        MessageBoxW(nullptr, L"Não foi possível listar esta pasta.", L"File Manager", MB_OK | MB_ICONWARNING);
    }
}

static void selectFolder(HWND owner) {
    fs::path selected;
    if (!browseForFolder(owner, selected, L"Escolha uma pasta")) return;
    currentPath = selected;
    refreshList();
}

static void goUp() {
    const fs::path parent = currentPath.parent_path();
    if (!parent.empty() && parent != currentPath && fs::exists(parent)) {
        currentPath = parent;
        refreshList();
    }
}

static void createFolder(HWND owner) {
    std::error_code ec;
    fs::path candidate = currentPath / L"Nova pasta";
    for (unsigned int suffix = 2; fs::exists(candidate, ec) && suffix < 10000; ++suffix) {
        candidate = currentPath / (L"Nova pasta (" + std::to_wstring(suffix) + L")");
        ec.clear();
    }
    fs::create_directory(candidate, ec);
    if (ec) MessageBoxW(owner, L"Não foi possível criar a pasta.", L"File Manager", MB_OK | MB_ICONERROR);
    refreshList();
}

static void copyOrMove(HWND owner, bool move) {
    fs::path source, destination;
    if (!selectedPath(source)) {
        MessageBoxW(owner, L"Selecione um item primeiro.", L"File Manager", MB_OK | MB_ICONINFORMATION);
        return;
    }
    if (!browseForFolder(owner, destination, L"Escolha a pasta de destino")) return;
    if (!fs::exists(destination)) return;
    if (fs::is_directory(source) && isSameOrInside(destination, source)) {
        MessageBoxW(owner, L"A pasta de destino não pode ficar dentro da origem.", L"File Manager", MB_OK | MB_ICONWARNING);
        return;
    }
    const fs::path target = destination / source.filename();
    std::error_code ec;
    if (fs::exists(target, ec)) {
        MessageBoxW(owner, L"Já existe um item com esse nome no destino. Nada foi sobrescrito.",
                    L"File Manager", MB_OK | MB_ICONWARNING);
        return;
    }
    fs::copy(source, target, fs::copy_options::recursive, ec);
    if (ec) {
        MessageBoxW(owner, L"Falha ao copiar o item.", L"File Manager", MB_OK | MB_ICONERROR);
        return;
    }
    if (move) {
        fs::remove_all(source, ec);
        if (ec) {
            MessageBoxW(owner, L"A cópia foi criada, mas não foi possível excluir a origem.",
                        L"File Manager", MB_OK | MB_ICONWARNING);
        }
    }
    refreshList();
}

static void deleteSelected(HWND owner) {
    fs::path source;
    if (!selectedPath(source)) {
        MessageBoxW(owner, L"Selecione um item primeiro.", L"File Manager", MB_OK | MB_ICONINFORMATION);
        return;
    }
    if (MessageBoxW(owner, L"Excluir permanentemente o item selecionado?", L"Confirmar exclusão",
                    MB_YESNO | MB_ICONWARNING | MB_DEFBUTTON2) != IDYES) return;
    std::error_code ec;
    fs::remove_all(source, ec);
    if (ec) MessageBoxW(owner, L"Não foi possível excluir o item.", L"File Manager", MB_OK | MB_ICONERROR);
    refreshList();
}

static LRESULT CALLBACK windowProc(HWND window, UINT message, WPARAM wParam, LPARAM lParam) {
    switch (message) {
        case WM_CREATE:
            CreateWindowW(L"BUTTON", L"Escolher pasta", WS_CHILD | WS_VISIBLE,
                12, 12, 130, 32, window, reinterpret_cast<HMENU>(ID_CHOOSE), nullptr, nullptr);
            CreateWindowW(L"BUTTON", L"Acima", WS_CHILD | WS_VISIBLE,
                148, 12, 90, 32, window, reinterpret_cast<HMENU>(ID_UP), nullptr, nullptr);
            CreateWindowW(L"BUTTON", L"Nova pasta", WS_CHILD | WS_VISIBLE,
                244, 12, 110, 32, window, reinterpret_cast<HMENU>(ID_NEW_FOLDER), nullptr, nullptr);
            CreateWindowW(L"BUTTON", L"Copiar", WS_CHILD | WS_VISIBLE,
                360, 12, 90, 32, window, reinterpret_cast<HMENU>(ID_COPY), nullptr, nullptr);
            CreateWindowW(L"BUTTON", L"Mover", WS_CHILD | WS_VISIBLE,
                456, 12, 90, 32, window, reinterpret_cast<HMENU>(ID_MOVE), nullptr, nullptr);
            CreateWindowW(L"BUTTON", L"Excluir", WS_CHILD | WS_VISIBLE,
                552, 12, 90, 32, window, reinterpret_cast<HMENU>(ID_DELETE), nullptr, nullptr);
            pathLabel = CreateWindowW(L"STATIC", L"", WS_CHILD | WS_VISIBLE | SS_LEFT,
                12, 52, 740, 24, window, nullptr, nullptr, nullptr);
            listBox = CreateWindowW(L"LISTBOX", L"", WS_CHILD | WS_VISIBLE | WS_VSCROLL
                | WS_HSCROLL | LBS_NOTIFY | LBS_NOINTEGRALHEIGHT,
                12, 82, 740, 450, window, reinterpret_cast<HMENU>(ID_LIST), nullptr, nullptr);
            refreshList();
            return 0;
        case WM_COMMAND:
            switch (LOWORD(wParam)) {
                case ID_CHOOSE: selectFolder(window); return 0;
                case ID_UP: goUp(); return 0;
                case ID_NEW_FOLDER: createFolder(window); return 0;
                case ID_COPY: copyOrMove(window, false); return 0;
                case ID_MOVE: copyOrMove(window, true); return 0;
                case ID_DELETE: deleteSelected(window); return 0;
                case ID_LIST:
                    if (HIWORD(wParam) == LBN_DBLCLK) {
                        fs::path selected;
                        if (selectedPath(selected)) {
                            if (fs::is_directory(selected)) {
                                currentPath = selected;
                                refreshList();
                            } else {
                                MessageBoxW(window, selected.c_str(),
                                    L"Visualizador interno do Windows ainda não está disponível",
                                    MB_OK | MB_ICONINFORMATION);
                            }
                        }
                        return 0;
                    }
                    break;
            }
            return 0;
        case WM_SIZE:
            if (pathLabel) MoveWindow(pathLabel, 12, 52, LOWORD(lParam) - 24, 24, TRUE);
            if (listBox) MoveWindow(listBox, 12, 82, LOWORD(lParam) - 24, HIWORD(lParam) - 94, TRUE);
            return 0;
        case WM_DESTROY:
            PostQuitMessage(0);
            return 0;
    }
    return DefWindowProcW(window, message, wParam, lParam);
}

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE, PWSTR, int show) {
    const wchar_t className[] = L"FileManagerWindow";
    WNDCLASSW wc{};
    wc.lpfnWndProc = windowProc;
    wc.hInstance = instance;
    wc.lpszClassName = className;
    wc.hCursor = LoadCursor(nullptr, IDC_ARROW);
    wc.hbrBackground = reinterpret_cast<HBRUSH>(COLOR_WINDOW + 1);
    RegisterClassW(&wc);
    HWND window = CreateWindowExW(0, className, L"File Manager", WS_OVERLAPPEDWINDOW,
        CW_USEDEFAULT, CW_USEDEFAULT, 800, 620, nullptr, nullptr, instance, nullptr);
    if (!window) return 1;
    ShowWindow(window, show);
    MSG message{};
    while (GetMessageW(&message, nullptr, 0, 0) > 0) {
        TranslateMessage(&message);
        DispatchMessageW(&message);
    }
    return static_cast<int>(message.wParam);
}
