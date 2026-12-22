#!/usr/bin/env bash
# Generates a local signing key so `./gradlew assembleRelease` produces an
# installable, signed APK without any external service.
#
# This key is for personal/sideload builds only. Generate your own key (and keep
# it safe) before publishing to any store — a lost upload key cannot be replaced.
#
# Usage:  ./tools/generate-release-keystore.sh
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KEYSTORE_DIR="$ROOT_DIR/keystore"
KEYSTORE="$KEYSTORE_DIR/release.jks"

# Read credentials from the environment, falling back to keystore.properties.
PROPS="$ROOT_DIR/keystore.properties"
prop() {
  if [ -f "$PROPS" ]; then sed -n "s/^$1=//p" "$PROPS" | head -n 1; fi
}

STORE_PASSWORD="${SALAH_KEYSTORE_PASSWORD:-$(prop SALAH_KEYSTORE_PASSWORD)}"
KEY_PASSWORD="${SALAH_KEY_PASSWORD:-$(prop SALAH_KEY_PASSWORD)}"
KEY_ALIAS="${SALAH_KEY_ALIAS:-$(prop SALAH_KEY_ALIAS)}"

if [ -z "$STORE_PASSWORD" ] || [ -z "$KEY_PASSWORD" ] || [ -z "$KEY_ALIAS" ]; then
  echo "Missing signing values. Copy keystore.properties.example to keystore.properties and fill it in." >&2
  exit 1
fi

if [ -f "$KEYSTORE" ]; then
  echo "Keystore already exists: $KEYSTORE"
  exit 0
fi

KEYTOOL="keytool"
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/keytool" ]; then
  KEYTOOL="$JAVA_HOME/bin/keytool"
fi

mkdir -p "$KEYSTORE_DIR"
"$KEYTOOL" -genkeypair \
  -keystore "$KEYSTORE" \
  -storetype PKCS12 \
  -storepass "$STORE_PASSWORD" \
  -keypass "$KEY_PASSWORD" \
  -alias "$KEY_ALIAS" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10950 \
  -dname "CN=Salah Tracker, OU=Personal, O=Salah Tracker, L=, ST=, C=" >/dev/null

echo "Created $KEYSTORE (alias: $KEY_ALIAS)"
