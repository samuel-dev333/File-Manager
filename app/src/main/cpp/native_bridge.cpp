#include <jni.h>
#include <cstdint>
#include <cstdio>
#include "native_file_utils.h"

extern "C" JNIEXPORT jstring JNICALL
Java_com_samuel_filemanager_NativeBridge_formatBytes(
        JNIEnv* env, jclass, jlong signedBytes) {
    const uint64_t bytes = signedBytes < 0 ? 0 : static_cast<uint64_t>(signedBytes);
    static const char* units[] = {"B", "KB", "MB", "GB", "TB"};
    const int unit = fm_unit_index(bytes);
    double value = static_cast<double>(bytes);
    for (int i = 0; i < unit; ++i) value /= 1024.0;
    char output[64];
    if (unit == 0) std::snprintf(output, sizeof(output), "%llu B",
                                 static_cast<unsigned long long>(bytes));
    else std::snprintf(output, sizeof(output), "%.2f %s", value, units[unit]);
    return env->NewStringUTF(output);
}
