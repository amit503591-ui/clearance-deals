#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_FILE="${1:-deals-ldtp-release.jks}"
KEY_ALIAS="${2:-deals-ldtp-key}"
GITHUB_REPO="${3:-${GITHUB_REPOSITORY:-amit503591-ui/clearance-deals}}"

echo "================================================================="
echo " Deals LDTP (com.ldtp.deals) - Release Keystore Generator"
echo " Google Play Protect & Play Console Compatible (RSA 4096-bit)"
echo "================================================================="
echo ""

if [ -f "$KEYSTORE_FILE" ]; then
  echo "Error: $KEYSTORE_FILE already exists. Move or rename it first so you never overwrite your signing key."
  exit 1
fi

read -rsp "Enter a strong Keystore Password (min 12 chars): " STORE_PASS
echo ""
if [ "${#STORE_PASS}" -lt 6 ]; then
  echo "Error: Password must be at least 6 characters (12+ recommended)."
  exit 1
fi
read -rsp "Enter a strong Key Password (or press Enter to reuse Keystore Password): " KEY_PASS
echo ""
KEY_PASS="${KEY_PASS:-$STORE_PASS}"

if command -v keytool >/dev/null 2>&1; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE_FILE" \
    -storetype PKCS12 \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 4096 \
    -validity 10000 \
    -storepass "$STORE_PASS" \
    -keypass "$KEY_PASS" \
    -dname "CN=Deals LDTP, OU=Mobile, O=LDTP, L=City, ST=State, C=US"
elif command -v openssl >/dev/null 2>&1; then
  TMP_DIR="$(mktemp -d)"
  trap 'rm -rf "$TMP_DIR"' EXIT
  export STORE_PASS
  openssl req -x509 -newkey rsa:4096 -sha256 -days 10000 -nodes \
    -keyout "$TMP_DIR/key.pem" \
    -out "$TMP_DIR/cert.pem" \
    -subj "/CN=Deals LDTP/OU=Mobile/O=LDTP/L=City/ST=State/C=US"
  openssl pkcs12 -export \
    -in "$TMP_DIR/cert.pem" \
    -inkey "$TMP_DIR/key.pem" \
    -name "$KEY_ALIAS" \
    -out "$KEYSTORE_FILE" \
    -passout env:STORE_PASS
  unset STORE_PASS
else
  echo "Error: Neither 'keytool' nor 'openssl' was found. Run inside GitHub Codespaces or install OpenSSL / OpenJDK 17."
  exit 1
fi

KEYSTORE_B64="$(base64 -w 0 "$KEYSTORE_FILE" 2>/dev/null || base64 "$KEYSTORE_FILE" | tr -d '\n')"

echo ""
echo "Keystore generated: $KEYSTORE_FILE"
echo "NEVER commit this file to Git! Back it up securely (losing it prevents in-place app updates)."
echo ""

if command -v keytool >/dev/null 2>&1; then
  echo "--- SHA-256 Certificate Fingerprint (for Play Console & assetlinks.json) ---"
  keytool -list -v -keystore "$KEYSTORE_FILE" -alias "$KEY_ALIAS" -storepass "$STORE_PASS" | grep -E "SHA1:|SHA256:" || true
  echo ""
fi

if command -v gh >/dev/null 2>&1 && gh auth status >/dev/null 2>&1; then
  read -rp "Upload signing secrets directly to GitHub repo ($GITHUB_REPO) and trigger signed APK release now? [Y/n]: " UPLOAD_NOW
  UPLOAD_NOW="${UPLOAD_NOW:-Y}"
  if [[ "$UPLOAD_NOW" =~ ^[Yy]$ ]]; then
    if printf '%s' "$KEYSTORE_B64" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$GITHUB_REPO" \
      && printf '%s' "$STORE_PASS" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$GITHUB_REPO" \
      && printf '%s' "$KEY_ALIAS" | gh secret set ANDROID_KEY_ALIAS --repo "$GITHUB_REPO" \
      && printf '%s' "$KEY_PASS" | gh secret set ANDROID_KEY_PASSWORD --repo "$GITHUB_REPO"; then
      echo "All 4 signing secrets uploaded to $GITHUB_REPO!"
      gh workflow run android-release.yml --repo "$GITHUB_REPO" -f publish_release=true || true
      echo "Signed APK release build triggered! Check: https://github.com/$GITHUB_REPO/actions"
      exit 0
    else
      echo ""
      echo "Note: Current GitHub token cannot write repository secrets automatically. Copy the values below into GitHub Settings instead."
      echo ""
    fi
  fi
fi

echo "--- Add these Repository Secrets at: ---"
echo "https://github.com/$GITHUB_REPO/settings/secrets/actions"
echo "(Make sure to add them under 'Repository secrets', NOT 'Environment secrets')"
echo ""
echo "1. ANDROID_KEYSTORE_BASE64   = (copy single line below)"
echo "2. ANDROID_KEYSTORE_PASSWORD = <your keystore password>"
echo "3. ANDROID_KEY_ALIAS         = $KEY_ALIAS"
echo "4. ANDROID_KEY_PASSWORD      = <your key password>"
echo ""
echo "$KEYSTORE_B64"
echo ""
