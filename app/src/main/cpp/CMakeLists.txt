# CMakeLists.txt for WebToApp Crypto Engine

cmake_minimum_required(VERSION 3.22.1)

project("crypto_engine")

#  C++ 
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

function(enable_16kb_page_support target_name)
    #  16 KB ELF ， Android 15+ 。
    target_link_options(${target_name} PRIVATE "-Wl,-z,max-page-size=16384")
endfunction()

# （crypto_engine ）
# ： add_compile_options， node_bridge  JNI 

# 
set(CRYPTO_SOURCES
    crypto_engine.cpp
    anti_debug.cpp
    integrity_check.cpp
    aes_gcm.cpp
)

# 
add_library(
    crypto_engine
    SHARED
    ${CRYPTO_SOURCES}
)
enable_16kb_page_support(crypto_engine)

# crypto_engine ：、
target_compile_options(crypto_engine PRIVATE
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
)

# ==================== Node.js Bridge ====================
# JNI ： dlopen  libnode.so  node::Start()
add_library(
    node_bridge
    SHARED
    node_bridge.cpp
)
enable_16kb_page_support(node_bridge)

#  Android 
find_library(
    log-lib
    log
)

# 
target_link_libraries(
    crypto_engine
    ${log-lib}
)

# crypto_engine  strip 
set_target_properties(crypto_engine PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all"
)

# ==================== Optimized Crypto () ====================
# :  S-Box,  PBKDF2-HMAC-SHA256 (RFC 2898),
#       HKDF (RFC 5869), HMAC-SHA256 (RFC 2104), 4x CTR 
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

# node_bridge ： JNI （ -fvisibility=hidden）
target_compile_options(node_bridge PRIVATE
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
)

# node_bridge  gc-sections， strip（ JNI ）
set_target_properties(node_bridge PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections"
)

# ==================== Hardware Control () ====================
# JNI ： sysfs / ioctl / input  Android API
add_library(
    hardware_control
    SHARED
    hardware_control.c
)
enable_16kb_page_support(hardware_control)

#  C11 
set_property(TARGET hardware_control PROPERTY C_STANDARD 11)

# ： JNI ，
target_compile_options(hardware_control PRIVATE
    -ffunction-sections
    -fdata-sections
    -O2
    -DNDEBUG
    -Wall
    -Wextra
)

#  log (Android ) + m (: sin/cos/sqrt)
target_link_libraries(
    hardware_control
    ${log-lib}
    m
)

#  gc-sections， JNI 
set_target_properties(hardware_control PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections"
)

# ==================== APK Optimizer (APK ) ====================
# C  ZIP  + ， APK
add_library(
    apk_optimizer
    SHARED
    apk_optimizer.c
)
enable_16kb_page_support(apk_optimizer)

#  C11 
set_property(TARGET apk_optimizer PROPERTY C_STANDARD 11)

#  zlib (Android NDK )
find_library(z-lib z)

# ： (-Os) +  + LTO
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

#  zlib (DEFLATE ) + log (Android )
target_link_libraries(
    apk_optimizer
    ${log-lib}
    ${z-lib}
)

# LTO + gc-sections + strip ()
set_target_properties(apk_optimizer PROPERTIES
    LINK_FLAGS "-Wl,--gc-sections -Wl,--strip-all -flto"
)

# ==================== Performance Engine () ====================
# C ：URL 、MIME 、mmap I/O、 JS 
add_library(
    perf_engine
    SHARED
    perf_engine.c
)
enable_16kb_page_support(perf_engine)

set_property(TARGET perf_engine PROPERTY C_STANDARD 11)

# -O3  ()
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

# ==================== System Optimizer () ====================
# C ：CPU 、、OOM 、I/O 、
add_library(
    sys_optimizer
    SHARED
    sys_optimizer.c
)
enable_16kb_page_support(sys_optimizer)

set_property(TARGET sys_optimizer PROPERTY C_STANDARD 11)

# -O3 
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

# ==================== Browser Kernel () ====================
#  WebView : navigator/chrome/WebGL/Permissions/Error stack 
add_library(
    browser_kernel
    SHARED
    browser_kernel.c
)
enable_16kb_page_support(browser_kernel)

set_property(TARGET browser_kernel PROPERTY C_STANDARD 11)

# -Os  (,  -O3 )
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
