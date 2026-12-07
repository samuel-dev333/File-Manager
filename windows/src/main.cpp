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
namespace fs = std::filesystem;
static HWND listBox = nullptr;
static fs::path currentPath = fs::current_path();

static void refreshList() {
    SendMessageW(listBox, LB_RESETCONTENT, 0, 0);
    const auto heading = L"Folder: " + currentPath.wstring();
    SendMessageW(listBox, LB_ADDSTRING, 0, reinterpret_cast<LPARAM>(heading.c_str()));
    try {
        for (const auto& item : fs::directory_iterator(currentPath)) {
            const auto label = (item.is_directory() ? L"[FOLDER] " : L"[FILE] ")
                    + item.path().filename().wstring();
            SendMessageW(listBox, LB_ADDSTRING, 0, reinterpret_cast<LPARAM>(label.c_str()));
        }
    } catch (...) {
        SendMessageW(listBox, LB_ADDSTRING, 0,
                     reinterpret_cast<LPARAM>(L"Cannot list this folder."));
    }
}

static void selectFolder(HWND owner) {
    BROWSEINFOW info{};
    info.hwndOwner = owner;
    info.lpszTitle = L"Choose a folder";
    PIDLIST_ABSOLUTE selected = SHBrowseForFolderW(&info);
    if (!selected) return;
    wchar_t path[MAX_PATH] = {};
    if (SHGetPathFromIDListW(selected, path)) {
        currentPath = fs::path(path);
        refreshList();
    }
    CoTaskMemFree(selected);
}

static LRESULT CALLBACK windowProc(HWND window, UINT message, WPARAM wParam, LPARAM lParam) {
    switch (message) {
        case WM_CREATE:
            CreateWindowW(L"BUTTON", L"Choose folder", WS_CHILD | WS_VISIBLE,
                12, 12, 150, 32, window, reinterpret_cast<HMENU>(1), nullptr, nullptr);
            listBox = CreateWindowW(L"LISTBOX", L"", WS_CHILD | WS_VISIBLE | WS_VSCROLL,
                12, 56, 740, 480, window, nullptr, nullptr, nullptr);
            refreshList();
            return 0;
        case WM_COMMAND:
            if (LOWORD(wParam) == 1) selectFolder(window);
            return 0;
        case WM_SIZE:
            if (listBox) MoveWindow(listBox, 12, 56, LOWORD(lParam)-24, HIWORD(lParam)-68, TRUE);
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
