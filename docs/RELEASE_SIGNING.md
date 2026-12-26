# Release Signing Guide — Cyber Raksha AI

> **CRITICAL BACKUP WARNING:** If the release keystore file (`cyberraksha-release.jks`) or its password is lost, **existing users can NEVER update in place** — they would have to uninstall and reinstall the app. Back up both the `.jks` file and `keystore.properties` immediately to an offline USB drive and/or password manager.

## Release Key Details (No Secrets)
- **Keystore Location (local, outside repo):** `C:\Users\RAHUL\keys\cyberraksha-release.jks`
- **Alias:** `cyberraksha-release`
- **Algorithm:** RSA 2048-bit (`SHA256withRSA`)
- **Validity:** 10,000 days (until May 13, 2054)
- **Certificate SHA-256 Fingerprint:** `77:CC:EF:EE:90:7E:CC:DD:F6:CD:56:19:B6:3C:97:45:62:F9:4A:7C:C1:80:E3:D1:0A:11:0A:3C:72:AE:B6:10`
- **Signature Schemes:** APK Signature Scheme v2 + v3 enabled
- **Config File (git-ignored):** `keystore.properties` in repo root (see `keystore.properties.example`)

## Signing Behavior
- Release builds (`assembleRelease`) **fail loudly** if `keystore.properties` is missing — they never fall back to the Android Debug certificate.
- Debug builds continue using the local debug keystore.
- First-time break notice: any device running an older debug-signed APK (`CN=Android Debug`) must **uninstall it once** before installing the release-signed `CyberRaksha-v1.0.1.apk`.
- Version discipline: `versionCode` must strictly increase for every shared APK (currently `versionCode = 2`, `versionName = "1.0.1"`).
