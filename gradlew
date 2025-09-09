#!/usr/bin/env sh
# Minimal gradlew shim for environments without the full wrapper.
# If `gradle` is available in PATH it will be used. Otherwise this script
# attempts to download and extract the distribution specified in
# `gradle/wrapper/gradle-wrapper.properties` and run it.

if command -v gradle >/dev/null 2>&1; then
	exec gradle "$@"
fi

DIST_URL="https://services.gradle.org/distributions/gradle-8.13-bin.zip"
TARGET="$HOME/.gradle/wrapper/dists/gradle-8.13"
ZIP="$TARGET/gradle-8.13-bin.zip"

mkdir -p "$TARGET"
if [ ! -f "$ZIP" ]; then
	echo "Downloading Gradle distribution..."
	curl -L -o "$ZIP" "$DIST_URL"
fi

echo "Extracting distribution..."
unzip -o "$ZIP" -d "$TARGET"

EXTR=$(ls -d "$TARGET"/*/ | head -n 1)
if [ -n "$EXTR" ]; then
	exec "$EXTR/bin/gradle" "$@"
else
	echo "Failed to find extracted Gradle distribution."
	exit 1
fi
