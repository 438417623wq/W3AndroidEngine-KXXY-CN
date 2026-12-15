#!/usr/bin/env bash
# 精简环境构建：保留 JDK / git / 基础工具所需的 PATH
JH='C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot'
JHP='/c/Program Files/Eclipse Adoptium/jdk-21.0.13.9-hotspot'
cd "F:/War3 cn" || exit 1
env -i HOME="$HOME" \
  PATH="$JHP/bin:/mingw64/bin:/usr/bin:/bin:/c/Windows/system32:/c/Windows" \
  JAVA_HOME="$JH" \
  ./gradlew "$@" --no-daemon -Dorg.gradle.jvmargs=-Xmx2048m
