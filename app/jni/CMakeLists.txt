cmake_minimum_required(VERSION 3.22.1)
project("native_app" LANGUAGES C CXX)

add_library(
    native_app
    SHARED
    native_app.cpp
)

target_include_directories(native_app PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})

find_library(log-lib log)
target_link_libraries(native_app ${log-lib})
