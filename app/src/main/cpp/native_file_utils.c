#include "native_file_utils.h"

int fm_unit_index(uint64_t bytes) {
    uint64_t value = bytes;
    int unit = 0;
    while (value >= 1024 && unit < 4) {
        value /= 1024;
        ++unit;
    }
    return unit;
}
