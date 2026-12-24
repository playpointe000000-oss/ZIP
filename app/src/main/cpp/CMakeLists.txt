cmake_minimum_required(VERSION 3.22)
project(cvix CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(cvix SHARED native-lib.cpp)
target_link_options(cvix PRIVATE
    "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384"
    "-Wl,--gc-sections" "-Wl,-s")
target_compile_options(cvix PRIVATE
    -fvisibility=hidden -fvisibility-inlines-hidden -fstack-protector-strong)

add_executable(cvixhelper helper.cpp)
set_target_properties(cvixhelper PROPERTIES SUFFIX ".so" OUTPUT_NAME "cvixhelper")
target_link_options(cvixhelper PRIVATE
    "-Wl,-z,max-page-size=16384" "-Wl,--gc-sections" "-Wl,-s")
