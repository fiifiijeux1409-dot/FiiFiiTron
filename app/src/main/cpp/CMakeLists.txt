
cmake_minimum_required(VERSION 3.22.1)

project(FiiFiiTronNative LANGUAGES C CXX)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(SAMEBOY_LIBRARY
    "${CMAKE_CURRENT_LIST_DIR}/../jniLibs/${ANDROID_ABI}/libsameboy.so"
)

set(SAMEBOY_INCLUDE
    "${CMAKE_CURRENT_LIST_DIR}/include"
)

if(NOT EXISTS "${SAMEBOY_LIBRARY}")
    message(FATAL_ERROR
        "Bibliothèque SameBoy introuvable : ${SAMEBOY_LIBRARY}"
    )
endif()

if(NOT EXISTS "${SAMEBOY_INCLUDE}/sameboy/gb.h")
    message(FATAL_ERROR
        "En-têtes SameBoy introuvables."
    )
endif()

add_library(sameboy SHARED IMPORTED)

set_target_properties(sameboy PROPERTIES
    IMPORTED_LOCATION "${SAMEBOY_LIBRARY}"
    IMPORTED_SONAME "libsameboy.so"
)

add_library(fiifiitron SHARED
    native-lib.cpp
)

target_include_directories(fiifiitron PRIVATE
    "${SAMEBOY_INCLUDE}"
)

find_library(log-lib log)

target_link_libraries(fiifiitron
    sameboy
    ${log-lib}
    m
)
