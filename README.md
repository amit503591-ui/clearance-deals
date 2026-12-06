# Clearance Deals — Pure Native Android App (`com.ldtp.deals`)

> 100% Native Android application built in **Kotlin 2.0 + Jetpack Compose (Material 3)** for **[deals.ldtp.com](https://deals.ldtp.com/)**, compliant with **Google Play Protect guidelines** and configured with automated GitHub Actions signed APK & Play Store AAB releases.

---

## Pure Native Android Architecture (`android/`)

The compiled Android app requires **zero web/Node/JavaScript runtime** — every screen, filter, offline store, theme, and gesture is built natively in Kotlin + Jetpack Compose:

- `android/app/src/main/java/com/ldtp/deals/MainActivity.kt` — Edge-to-edge `ComponentActivity`, live `ConnectivityManager` network observer, HTTPS external browser launcher, and Android Share Sheet.
- `android/app/src/main/java/com/ldtp/deals/model/DealModels.kt` — Native Kotlin models (`Deal`, `DealCategory`, `ThemeMode`, `AccentPalette`, `SortOption`, `PriceFilter`).
- `android/app/src/main/java/com/ldtp/deals/data/DealsRepository.kt` — Strict HTTPS WordPress REST API client (`https://deals.ldtp.com/wp-json/wp/v2/` & `?rest_route=/wp/v2/`) + local Android `SharedPreferences` offline cache and bookmarks.
- `android/app/src/main/java/com/ldtp/deals/ui/theme/Theme.kt` — Material 3 DayNight theming with **AMOLED Pure-Black (`#000000`)**, Slate Dark, Light Mode, and 5 Material You accents.
- `android/app/src/main/java/com/ldtp/deals/ui/DealsApp.kt` — Complete Jetpack Compose UI: Latest Deals feed with `PullToRefreshBox`, Coil image caching, Deal Detail `ModalBottomSheet`, hardened live WebView (`deals.ldtp.com` with `SwipeRefreshLayout`), Categories, Saved Bookmarks, Offline Manager, and Play Protect specs.

---

## Automated Signed APK & AAB Releases (GitHub Actions)

Every push to `main`, version tag (`v*`), or manual dispatch runs `.github/workflows/android-release.yml` using **JDK 17 + Android SDK 35 + Gradle 8.9** directly:
1. Compiles the pure Kotlin + Jetpack Compose app (`com.ldtp.deals`, `minSdk 24`, `targetSdk 35`) with R8 shrinking & resource optimization.
2. Signs both the **APK** (`DealsLDTP-release.apk`) and **Google Play App Bundle** (`DealsLDTP-vX.Y.Z-signed.aab`) with APK Signature Schemes **V1 + V2 + V3 + V4**.
3. Verifies signatures using `apksigner verify --verbose --print-certs` and computes `SHA256SUMS.txt`.
4. Publishes the signed `.apk`, `.aab`, and checksums automatically to **GitHub Releases**.

### One-Time Keystore & GitHub Secrets Setup

1. Generate your RSA-4096 release keystore locally:
   ```bash
   ./scripts/generate-keystore.sh
   ```
   *(Never commit `.jks`/`.keystore` files to Git; `.gitignore` already excludes them.)*

2. Add these 4 Secrets in **GitHub Repository → Settings → Secrets and variables → Actions**:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`

3. Push to `main` or push a release tag (`git tag v1.0.0 && git push --tags`) to generate and publish your Play Protect-signed APK & AAB.

---

## Google Play Protect Compliance Checklist

| Guideline | Implementation |
|---|---|
| **Target SDK** | `compileSdk = 35`, `targetSdk = 35` (Android 15), `minSdk = 24` (Android 7.0+) |
| **Release Signing** | Persistent RSA-4096 keystore, V1/V2/V3/V4 schemes verified via `apksigner` |
| **Minimal Permissions** | `INTERNET` & `ACCESS_NETWORK_STATE` only (zero storage, location, camera, or `QUERY_ALL_PACKAGES`) |
| **Strict HTTPS** | `android:usesCleartextTraffic="false"` + `network_security_config.xml` (system CAs only) |
| **Hardened WebView** | `allowFileAccess=false`, `allowContentAccess=false`, `MIXED_CONTENT_NEVER_ALLOW`, Google Safe Browsing |
| **Safe External Links** | External `https://` links open in the default Android browser via `ACTION_VIEW`; non-HTTPS schemes blocked |
| **Release Hardening** | `isDebuggable = false`, `isMinifyEnabled = true`, `isShrinkResources = true` (R8) |
| **Privacy** | `android:allowBackup="false"` + Android 12+ `data_extraction_rules.xml` |

---

## Building Locally

```bash
# Build native Android release APK & AAB (requires JDK 17 + Android SDK 35 + Gradle 8.9)
npm run android:build
```

---

## License

MIT License. Deal feeds powered by [deals.ldtp.com](https://deals.ldtp.com/).
