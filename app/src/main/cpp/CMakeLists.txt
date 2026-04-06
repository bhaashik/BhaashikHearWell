cmake_minimum_required(VERSION 3.22.1)

project("hearwell_audio")

if(DEFINED OBOE_PREFAB_DIR)
    set(OBOE_MODULE_DIR "${OBOE_PREFAB_DIR}")
else()
    set(OBOE_MODULE_DIR "${CMAKE_SOURCE_DIR}/../../../build/generated/oboe/prefab/modules/oboe")
endif()
set(OBOE_INCLUDE_DIR "${OBOE_MODULE_DIR}/include")
set(OBOE_SHARED_LIB "${OBOE_MODULE_DIR}/libs/android.${ANDROID_ABI}/liboboe.so")

add_library(oboe SHARED IMPORTED)
set_target_properties(
    oboe
    PROPERTIES
    IMPORTED_LOCATION "${OBOE_SHARED_LIB}"
    INTERFACE_INCLUDE_DIRECTORIES "${OBOE_INCLUDE_DIR}"
)

add_library(
    hearwell_audio
    SHARED
    native-lib.cpp
)

target_link_libraries(
    hearwell_audio
    oboe
    log
)
