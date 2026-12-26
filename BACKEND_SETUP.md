# SARFE AI — Backend, Security, Testing & Build Guide

Developed by **SARFE ALAM**

## 1. Architecture Overview
- **AI Brain:** Google Gemini accessed securely through **Firebase AI Logic (`Firebase.ai`)** with **Firebase App Check** (reCAPTCHA Enterprise in release, DebugAppCheckProviderFactory in debug). **No Gemini API key is stored in the APK.**
- **Models:** Primary `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with split-timeout automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
- **Auth:** Google Sign-In via Jetpack **Credential Manager** (`GetSignInWithGoogleOption`).
- **Database:** Cloud Firestore Enterprise Edition (`ai-studio-android-sarfeai-65a15013-b675-41ee-ab42-69e303c80d68`).
- **License System:** Zero-trust SHA-256 hashed license registry (`/license_registry/{licenseHash}`) with device binding, expiration, activation limits, and revocation enforced by `firestore.rules`. Optional Cloud Function provided at `functions/index.js`.

## 2. Issuing a Real License Key
No master key is hardcoded in the APK. To issue a license:
1. Sign into Sarfe AI with the verified admin account (`sarfealam.mmm77@gmail.com`) and open the **License → Admin Issuer** panel inside the app to create/revoke real Firestore license keys (recommended).
2. Or manually create a document in Firestore at:
   `license_registry/{SHA256_HEX_LOWERCASE_OF_UPPERCASE_TRIMMED_KEY}`
   with fields: `planName`, `status` (`"ACTIVE"`), `maxDevices` (`1..10`), `boundDevices` (`[]`), `expiresAt` (Timestamp), `issuedBy` (Admin UID), `label`, `createdAt`, `updatedAt`.

## 3. Firestore Rules Testing
Run against the local Firestore emulator (port `8085`):
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## 4. Building the APK
```bash
./gradlew :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
For Play Store release builds, configure your upload keystore via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `./gradlew :app:bundleRelease`.

## 5. Google Play & Privacy Compliance
- Calling uses `ACTION_DIAL` after user confirmation (no silent/hidden calls).
- SMS uses `ACTION_SENDTO` after user confirmation (no restricted SMS role needed).
- Installed apps use explicit `<queries>` entries (no `QUERY_ALL_PACKAGES`).
- Media attachment for Social drafts uses zero-permission Android Photo Picker (`PickVisualMedia`).
- Stop-All Automation button immediately halts TTS, listening, and active AI jobs.
