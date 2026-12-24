#!/bin/sh
# Compiles the library for Java 11 and runs its tests, with nothing but a JDK (11 or later).
set -eu
cd "$(dirname "$0")"
BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
mkdir -p target/check
"${BIN}javac" --release 11 -encoding UTF-8 -Xlint:all -Werror -d target/check $(find src -name '*.java')
"${BIN}java" -cp target/check com.postilon.Checks
