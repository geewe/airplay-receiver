#!/bin/bash
# Build the tvOS-styled AirPlay receiver (GPLv3 fork of jqssun/android-airplay-server UI).
# Native .so files are the prebuilt armeabi-v7a libraries from upstream v0.0.36 in app/src/main/jniLibs.
# Requirements: JDK 17+, Android SDK (platform android-36, build-tools 37), network for Gradle deps.
set -e
cd "$(dirname "$0")"
# local.properties points at SDK + keystore. If the Mac system proxy (192.168.2.24:7890) breaks dl.google.com,
# gradle.properties already sets systemProp.http.nonProxyHosts=* to bypass it.
./gradlew assembleRelease --no-daemon --console=plain
cp app/build/outputs/apk/release/app-release.apk ./TvBoxAirPlayReceiver.apk
ls -lh ./TvBoxAirPlayReceiver.apk
