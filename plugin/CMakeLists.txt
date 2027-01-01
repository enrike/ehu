cmake_minimum_required(VERSION 3.15...3.24)

if(NOT CMAKE_BUILD_TYPE)
  set(CMAKE_BUILD_TYPE Release CACHE STRING "")
endif()
set(CMAKE_OSX_DEPLOYMENT_TARGET 10.15 CACHE STRING "")
set(CMAKE_OSX_ARCHITECTURES "arm64;x86_64" CACHE STRING "")
set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>") # no Visual C++ runtime to install

project(FeedbackResonator VERSION 1.0.0 LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# DPF makes the LV2 and VST3 from the same code. To update it, change the commit.
include(FetchContent)
FetchContent_Declare(dpf URL https://github.com/DISTRHO/DPF/archive/b2db699be0a10fb06690313ac5e097bfb4fe5d66.tar.gz)
FetchContent_MakeAvailable(dpf)

dpf_add_plugin(FeedbackResonator TARGETS lv2 vst3 FILES_DSP FeedbackResonatorPlugin.cpp)
target_include_directories(FeedbackResonator PUBLIC .)
