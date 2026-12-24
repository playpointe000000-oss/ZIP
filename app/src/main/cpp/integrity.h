#pragma once
#include <cstdint>
#include <cstddef>

// يتعمّر آلياً بـ tools/init.sh. أصفار = الفحص يتخطّى.
static constexpr char kExpectedCertSha256[] =
    "0000000000000000000000000000000000000000000000000000000000000000";

static inline bool ct_equal(const char* a, const char* b, size_t n) {
    uint8_t d = 0;
    for (size_t i = 0; i < n; i++) d |= (uint8_t)(a[i] ^ b[i]);
    return d == 0;
}
