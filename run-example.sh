#!/usr/bin/env sh
set -eu

rm -rf build
mkdir -p build/classes build/test-classes
javac -d build/classes $(find src/main/java -name '*.java')
javac -cp build/classes -d build/test-classes $(find src/test/java -name '*.java')
java -cp build/classes:build/test-classes learning.logistics.ShipmentLogServiceTest

if [ "${1:-}" = "live" ]; then
  java -cp build/classes learning.logistics.LogisticsLesson
fi
