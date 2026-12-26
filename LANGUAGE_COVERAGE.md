# Cyber Raksha AI — 24-Language Coverage Report (v1.0.5)

Entire-app language shift completed. Catalog contains **717 keys total**:
- **713 translatable keys** (33 core + 25 extended `AppStringsExtra.kt` + 655 full-app `AppStringsFull.kt`) — **100% translated in all 24 languages**.
- **4 explicit acronym exceptions** (below, excluded from translatable percentage).

Every user-facing string found by inventory is wired through the catalog: Compose `Text`/labels/placeholders/dialogs, Toasts, notifications + channels, call-screening/SMS/notification-listener/VPN services, ViewModel messages, onboarding, settings, safety toolkit, and engine explanation phrases (dynamic localization). Shifting language recomposes the whole app instantly, persists, mirrors to background services, and mirrors layout RTL for Urdu/Sindhi/Kashmiri.

| Code | Language | RTL | Core (33) | Extended (25) | Full-App (655) | Translatable Total (713) |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| `en` | English | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `hi-Latn` | Hinglish | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `hi` | Hindi | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `bn` | Bengali | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `te` | Telugu | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `mr` | Marathi | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `ta` | Tamil | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `ur` | Urdu | Yes | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `gu` | Gujarati | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `kn` | Kannada | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `ml` | Malayalam | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `or` | Odia | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `pa` | Punjabi | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `as` | Assamese | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `mai` | Maithili | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `sa` | Sanskrit | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `ne` | Nepali | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `kok` | Konkani | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `sd` | Sindhi | Yes | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `doi` | Dogri | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `mni` | Manipuri (Meitei) | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `brx` | Bodo | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `sat` | Santhali | No | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |
| `ks` | Kashmiri | Yes | 33/33 (100%) | 25/25 (100%) | 655/655 (100%) | **713/713 (100%)** |

## Explicit Acronym Exceptions (4)
- `tabUpiQr` ("UPI/QR"), `tabOcr` ("OCR"), `tabAppsApk` ("Apps/APK"), `tabSimSwap` ("SIM-Swap") — technical acronyms kept in standard notation. Proper nouns/brands (Cyber Raksha, WhatsApp, Telegram, cybercrime.gov.in) and user/server content (names, numbers, message text, backend explanations) are not translated.

## Hardcoded-String Audit (`scripts/audit_hardcoded_strings.ps1`)
```
HARDCODED_UI_LINES_REMAINING=0
```
Before: 193 (v1.0.2) → 172 (v1.0.3) → 156 (v1.0.4) → **0 (v1.0.5)**. 632 literal replacements wired through `CurrentStrings.trf`.

## Translation-Quality Warning
AI/machine-assisted translations at 24-language scale will contain phrasing errors — especially Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri, Kashmiri, and Sanskrit. Native-speaker review is required before marketing "full support" for those languages. Coverage/completeness is verified; native-verified quality is not claimed.
