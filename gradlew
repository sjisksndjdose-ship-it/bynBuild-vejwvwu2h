#!/usr/bin/env sh
set -e

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
PROPS_FILE="$APP_HOME/gradle/wrapper/gradle-wrapper.properties"

if [ ! -f "$PROPS_FILE" ]; then
  echo "ERROR: Missing $PROPS_FILE" >&2
  exit 1
fi

# Strictly read distributionUrl from gradle-wrapper.properties (never fall back to system PATH gradle)
DIST_URL=$(grep -E '^distributionUrl=' "$PROPS_FILE" | head -n 1 | cut -d'=' -f2- | sed 's/\\:/:/g' | tr -d '\r')
if [ -z "$DIST_URL" ]; then
  echo "ERROR: distributionUrl not found in $PROPS_FILE" >&2
  exit 1
fi

ZIP_NAME=$(basename "$DIST_URL")
BASE_NAME="${ZIP_NAME%.zip}"
GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST_DIR="$GRADLE_USER_HOME/wrapper/dists/$BASE_NAME"
ZIP_PATH="$DIST_DIR/$ZIP_NAME"

# If official gradle-wrapper.jar exists, use it directly
if [ -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ] && command -v java >/dev/null 2>&1; then
  exec java -Dorg.gradle.appname=gradlew -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
fi

mkdir -p "$DIST_DIR"
if [ ! -f "$ZIP_PATH" ]; then
  echo "Downloading pinned Gradle distribution: $DIST_URL"
  curl -fsSL "$DIST_URL" -o "$ZIP_PATH"
fi

BIN_PATH=$(find "$DIST_DIR" -maxdepth 3 -type f -name gradle 2>/dev/null | head -n 1 || true)
if [ -z "$BIN_PATH" ]; then
  unzip -oq "$ZIP_PATH" -d "$DIST_DIR"
  BIN_PATH=$(find "$DIST_DIR" -maxdepth 3 -type f -name gradle | head -n 1)
fi

chmod +x "$BIN_PATH"
exec "$BIN_PATH" "$@"
