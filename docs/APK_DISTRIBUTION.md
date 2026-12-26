# Cyber Raksha AI v1.0.1 — APK Distribution Package (Ready, Not Published)

## 1. User Install Instructions (English)
1. Download **`CyberRaksha-v1.0.1.apk`** (~2.9 MB, **Android 8.0+ / API 26+** required).
2. Open the downloaded file. If prompted, enable **Allow from this source** for your browser or Files app.
3. If Google Play Protect shows *"App not from Play Store"*, tap **More details → Install anyway** (expected for direct APK sharing outside Play Store).
4. Open **Cyber Raksha AI** and follow onboarding to enable shields:
   - **Incoming SMS Permission (`RECEIVE_SMS`)**: scans incoming SMS broadcasts locally for scams (never reads inbox history).
   - **Call Screening Role**: warns/blocks known scam callers before ring.
   - **Notification Access**: checks incoming WhatsApp/Telegram previews (Gmail, Outlook, Instagram are opt-in OFF by default).
   - **Local DNS VPN Consent**: filters known malicious domains on-device (strict block mode is OFF by default).
   - **Post Notifications**: delivers explainable alerts with **Call 1930** and **Call Guardian** actions.
5. **Uninstalling / Disabling:** Disconnect DNS VPN inside the app, disable any shield toggle, or go to **Settings → Apps → Cyber Raksha AI → Uninstall**.

> **One-time notice for testers:** If you previously installed an old debug-signed APK (`CN=Android Debug`), **uninstall it once** before installing the release-signed `CyberRaksha-v1.0.1.apk`.

## 2. उपयोगकर्ता इंस्टॉलेशन निर्देश (हिन्दी)
1. **`CyberRaksha-v1.0.1.apk`** डाउनलोड करें (~2.9 MB, **Android 8.0+** आवश्यक)।
2. फ़ाइल खोलें और अनुमति माँगने पर **इस स्रोत से अनुमति दें** चालू करें।
3. यदि Play Protect चेतावनी दिखे (*Play Store से नहीं*), तो **अधिक विवरण → फिर भी इंस्टॉल करें** चुनें।
4. ऐप खोलें और सुरक्षा शील्ड चालू करें: SMS अनुमति (`RECEIVE_SMS`), कॉल स्क्रीनिंग, नोटिफिकेशन एक्सेस, लोकल DNS VPN और अलर्ट अनुमति।
5. किसी भी धोखाधड़ी पर तुरंत **1930** पर कॉल करें या `cybercrime.gov.in` पर रिपोर्ट करें।

## 3. Update Policy
- Every future shared APK **must** increment `versionCode` (currently `2`, `versionName = 1.0.1`) and be signed with the **same private release key** (`cyberraksha-release`).
- Same-key updates install smoothly in place and preserve language, guardian number, and threat history.
- Do **not** lose `C:\Users\RAHUL\keys\cyberraksha-release.jks` or `keystore.properties` (back up offline immediately).

## 4. Hosting Options Comparison (Not Published Yet)
| Option | Pros | Cons | Recommendation |
| :--- | :--- | :--- | :--- |
| **GitHub Releases** | Free, versioned, direct HTTPS APK link, shows SHA-256 hash cleanly | Less friendly for non-technical users | **Recommended primary host** |
| **Vercel Website Download Button** | Cleanest UX for citizens alongside landing page | Requires redeploy/blob host per release | Good companion link pointing to GitHub Release |
| **WhatsApp / Telegram Share** | Fastest for direct community sharing | No update channel, hard to verify hash | Share link to GitHub Release instead of raw APK |

## 5. Draft Release Notes — v1.0.1
- Real-time on-device SMS, Call Screening, Chat Notification, and DNS Web Protection shields.
- Safety Toolkit: UPI/QR Collect-Request checker, Screenshot OCR, downloaded `.apk` file scanner, Email spoofing checker, Family Code-Word verifier, and SIM-Swap emergency checklist.
- 24 Indian languages (English + Hinglish + 22 Eighth-Schedule languages, RTL for Urdu/Sindhi/Kashmiri).
- **Honest limitations:**
  - SMS protection is **warn-only** (Android restricts non-default SMS apps from blocking/deleting SMS).
  - Guardian alerts are **local-device + Call/SMS intents** (remote FCM push is not implemented).
  - ML Kit OCR/QR models download unbundled via Google Play Services on first use.
  - Core 37 UI keys are translated at 81%–100% across all 24 languages; ~160 secondary labels fall back to English.
  - Support / Cybercrime Reporting: **1930** Helpline · `https://cybercrime.gov.in`.
