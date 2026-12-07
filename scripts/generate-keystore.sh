#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_FILE="${1:-deals-ldtp-release.jks}"
KEY_ALIAS="${2:-deals-ldtp-key}"
GITHUB_REPO="${3:-amit503591-ui/clearance-deals}"

echo "================================================================="
echo " Deals LDTP (com.ldtp.deals) - Release Keystore Generator"
echo " Google Play Protect & Play Console Compatible (RSA 4096-bit)"
echo "================================================================="
echo ""

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: 'keytool' (from JDK 17+) is required. Please install OpenJDK 17 or run inside GitHub Codespaces."
  exit 1
fi

if [ -f "$KEYSTORE_FILE" ]; then
  echo "Error: $KEYSTORE_FILE already exists. Move or rename it first so you never overwrite your signing key."
  exit 1
fi

read -rsp "Enter a strong Keystore Password (min 12 chars): " STORE_PASS
echo ""
read -rsp "Enter a strong Key Password (or press Enter to reuse Keystore Password): " KEY_PASS
echo ""
KEY_PASS="${KEY_PASS:-$STORE_PASS}"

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

KEYSTORE_B64="$(base64 -w 0 "$KEYSTORE_FILE" 2>/dev/null || base64 "$KEYSTORE_FILE" | tr -d '\n')"

echo ""
echo "Keystore generated: $KEYSTORE_FILE"
echo "NEVER commit this file to Git! Back it up securely (losing it prevents in-place app updates)."
echo ""
echo "--- SHA-256 Certificate Fingerprint (for Play Console & assetlinks.json) ---"
keytool -list -v -keystore "$KEYSTORE_FILE" -alias "$KEY_ALIAS" -storepass "$STORE_PASS" | grep -E "SHA1:|SHA256:"
echo ""

if command -v gh >/dev/null 2>&1 && gh auth status >/dev/null 2>&1; then
  read -rp "Upload all 4 secrets directly to GitHub repo ($GITHUB_REPO) and trigger signed APK release now? [Y/n]: " UPLOAD_NOW
  UPLOAD_NOW="${UPLOAD_NOW:-Y}"
  if [[ "$UPLOAD_NOW" =~ ^[Yy]$ ]]; then
    printf '%s' "$KEYSTORE_B64" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$GITHUB_REPO"
    printf '%s' "$STORE_PASS" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$GITHUB_REPO"
    printf '%s' "$KEY_ALIAS" | gh secret set ANDROID_KEY_ALIAS --repo "$GITHUB_REPO"
    printf '%s' "$KEY_PASS" | gh secret set ANDROID_KEY_PASSWORD --repo "$GITHUB_REPO"
    echo "All 4 signing secrets uploaded to $GITHUB_REPO!"
    gh workflow run android-release.yml --repo "$GITHUB_REPO" -f publish_release=true || true
    echo "Signed APK release build triggered! Check: https://github.com/$GITHUB_REPO/actions"
    exit 0
  fi
fi

echo "--- Add these 4 GitHub Actions Secrets at: ---"
echo "https://github.com/$GITHUB_REPO/settings/secrets/actions"
echo ""
echo "1. ANDROID_KEYSTORE_BASE64   = (single line below)"
echo "2. ANDROID_KEYSTORE_PASSWORD = <your keystore password>"
echo "3. ANDROID_KEY_ALIAS         = $KEY_ALIAS"
echo "4. ANDROID_KEY_PASSWORD      = <your key password>"
echo ""
echo "$KEYSTORE_B64"
echo ""
