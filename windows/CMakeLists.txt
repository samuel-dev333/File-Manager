cmake_minimum_required(VERSION 3.20)
project(FileManagerWindows LANGUAGES CXX RC)

add_executable(FileManager WIN32
    src/main.cpp
    app.rc
)

target_compile_features(FileManager PRIVATE cxx_std_17)
target_compile_definitions(FileManager PRIVATE
    UNICODE
    _UNICODE
    WIN32_LEAN_AND_MEAN
    NOMINMAX
    WINVER=0x0A00
    _WIN32_WINNT=0x0A00
    NTDDI_VERSION=0x0A000006
)
target_link_libraries(FileManager PRIVATE shell32 ole32)
