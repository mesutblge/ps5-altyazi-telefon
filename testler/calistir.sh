#!/bin/bash
# Altyazı seçme/takip mantığının bilgisayarda testi (kotlinc gerekir)
set -e
cd "$(dirname "$0")"
kotlinc ../degisiklikler/android/app/src/main/java/com/metallic/chiaki/altyazi/AltyaziMantik.kt MantikTest.kt -include-runtime -d /tmp/altyazi-mantik-test.jar
java -Dfile.encoding=UTF-8 -cp /tmp/altyazi-mantik-test.jar MantikTestKt
