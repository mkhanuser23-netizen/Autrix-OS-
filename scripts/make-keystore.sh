#!/usr/bin/env bash
# Creates YOUR release keystore outside the repository and prints the variables to export.
# Keep the keystore and passwords safe: every future update must be signed with the same key.
set -euo pipefail
DEST="${1:-$HOME/.autrix/autrix-release.jks}"
ALIAS="${2:-autrix}"
mkdir -p "$(dirname "$DEST")"
if [ -e "$DEST" ]; then echo "Keystore already exists at $DEST (not overwriting)."; exit 1; fi
read -rsp "Choose a keystore password (6+ characters): " PW; echo
keytool -genkeypair -v -keystore "$DEST" -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "$PW" -keypass "$PW" -dname "CN=AUTRIX, O=AUTRIX"
chmod 600 "$DEST"
cat <<OUT

Keystore created: $DEST
Before building, run (do not commit these):
  export AUTRIX_KEYSTORE="$DEST"
  export AUTRIX_KEY_ALIAS="$ALIAS"
  export AUTRIX_KEYSTORE_PASSWORD='<your password>'
  export AUTRIX_KEY_PASSWORD='<your password>'
  ./gradlew assembleRelease
OUT
