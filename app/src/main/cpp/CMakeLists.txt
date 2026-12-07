cmake_minimum_required(VERSION 3.22.1)
project(FileManagerNative LANGUAGES C CXX)

add_library(filemanager_native SHARED
    native_bridge.cpp
    native_file_utils.c
)

target_compile_features(filemanager_native PRIVATE cxx_std_17)
target_compile_options(filemanager_native PRIVATE
    $<$<COMPILE_LANGUAGE:C>:-Wall;-Wextra>
    $<$<COMPILE_LANGUAGE:CXX>:-Wall;-Wextra>
)
