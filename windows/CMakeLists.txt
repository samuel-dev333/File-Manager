cmake_minimum_required(VERSION 3.20)

# Link the MSVC runtime statically so the app does not require shipping
# MSVC runtime DLLs beside the executable.
if(MSVC)
    set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>")
endif()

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

# app.rc embeds our explicit manifest. Disable the linker-generated default
# manifest to avoid CVT1100 (duplicate RT_MANIFEST resource).
if(MSVC)
    target_link_options(FileManager PRIVATE /MANIFEST:NO)
endif()

# These are Windows system libraries; no third-party DLL is currently required.
target_link_libraries(FileManager PRIVATE shell32 ole32)
