# CMakeLists.txt for WebToApp Crypto Engine

cmake_minimum_required(VERSION 3.18.1)

project("crypto_engine")

# Set C++ standard
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

function(enable_16kb_page_support target_name)
    if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
        target_link_options(${target_name} PRIVATE "-Wl,-z,max-page-size=16384")
    endif()
endfunction()

# crypto_engine module
set(CRYPTO_SOURCES
    crypto_engine.cpp
    anti_debug.cpp
    integrity_check.cpp
    aes_gcm.cpp
)

add_library(
    crypto_engine
    SHARED
    ${CRYPTO_SOURCES}
)
enable_16kb_page_support(crypto_engine)

# crypto_engine compilation options
target_compile_options(crypto_engine PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
)

# ==================== Node.js Bridge ====================
# JNI Bridge for Node.js interaction
add_library(
    node_bridge
    SHARED
    node_bridge.cpp
)
enable_16kb_page_support(node_bridge)

# Find Android log library
find_library(
    log-lib
    log
)

# Link log library to crypto_engine
target_link_libraries(
    crypto_engine
    ${log-lib}
)

# Strip symbols for crypto_engine
set_target_properties(crypto_engine PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)

# ==================== Optimized Crypto ====================
# Optimized crypto implementations: S-Box, PBKDF2-HMAC-SHA256, HKDF, HMAC-SHA256
add_library(
    crypto_optimized
    SHARED
    crypto_optimized.c
)
enable_16kb_page_support(crypto_optimized)

set_property(TARGET crypto_optimized PROPERTY C_STANDARD 11)

target_compile_options(crypto_optimized PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
    -Wall
    -Wextra
)

target_link_libraries(
    crypto_optimized
    ${log-lib}
)

set_target_properties(crypto_optimized PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)

target_link_libraries(
    node_bridge
    ${log-lib}
)

# Compilation options for node_bridge
target_compile_options(node_bridge PRIVATE
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
)

# GC sections for node_bridge
set_target_properties(node_bridge PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections"
)

# ==================== Hardware Control ====================
# Hardware control via sysfs / ioctl / input
add_library(
    hardware_control
    SHARED
    hardware_control.c
)
enable_16kb_page_support(hardware_control)

set_property(TARGET hardware_control PROPERTY C_STANDARD 11)

target_compile_options(hardware_control PRIVATE
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
    -Wall
    -Wextra
)

# Link log and math libraries
target_link_libraries(
    hardware_control
    ${log-lib}
    m
)

set_target_properties(hardware_control PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections"
)

# ==================== APK Optimizer ====================
# ZIP and APK structure optimization
add_library(
    apk_optimizer
    SHARED
    apk_optimizer.c
)
enable_16kb_page_support(apk_optimizer)

set_property(TARGET apk_optimizer PROPERTY C_STANDARD 11)

# Find zlib
find_library(z-lib z)

target_compile_options(apk_optimizer PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -Os
    -DNDEBUG
    -Wall
    -Wextra
    -flto
)

target_link_libraries(
    apk_optimizer
    ${log-lib}
    ${z-lib}
)

set_target_properties(apk_optimizer PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all -flto"
)

# ==================== Performance Engine ====================
# URL/MIME processing, mmap I/O, JS optimization
add_library(
    perf_engine
    SHARED
    perf_engine.c
)
enable_16kb_page_support(perf_engine)

set_property(TARGET perf_engine PROPERTY C_STANDARD 11)

target_compile_options(perf_engine PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -O3
    -DNDEBUG
    -Wall
    -Wextra
)

target_link_libraries(
    perf_engine
    ${log-lib}
)

set_target_properties(perf_engine PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)

# ==================== System Optimizer ====================
# CPU, OOM, and I/O optimization
add_library(
    sys_optimizer
    SHARED
    sys_optimizer.c
)
enable_16kb_page_support(sys_optimizer)

set_property(TARGET sys_optimizer PROPERTY C_STANDARD 11)

target_compile_options(sys_optimizer PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -O3
    -DNDEBUG
    -Wall
    -Wextra
)

target_link_libraries(
    sys_optimizer
    ${log-lib}
)

set_target_properties(sys_optimizer PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)

# ==================== Browser Kernel ====================
# WebView patches: navigator, chrome, WebGL, Permissions, Error stack
add_library(
    browser_kernel
    SHARED
    browser_kernel.c
)
enable_16kb_page_support(browser_kernel)

set_property(TARGET browser_kernel PROPERTY C_STANDARD 11)

target_compile_options(browser_kernel PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -Os
    -DNDEBUG
    -Wall
    -Wextra
)

target_link_libraries(
    browser_kernel
    ${log-lib}
)

set_target_properties(browser_kernel PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)
