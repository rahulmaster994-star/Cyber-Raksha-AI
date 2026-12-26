# Cyber Raksha AI — 24-Language Coverage Report

Generated directly from `LanguageSupportTest` (`TEST-com.cyberraksha.ai.LanguageSupportTest.xml`) against `AppStringsCatalog.kt` (37 structured UI keys across navigation, safety/alert actions, posture labels, screen titles, accessibility toggles, toolkit tabs, and call actions).

| Code | Language | RTL | Keys Translated | Total Keys | Coverage % | Fallback Keys (English) |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `en` | English | No | 37 | 37 | **100%** | None |
| `hi-Latn` | Hinglish | No | 30 | 37 | **81%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap`, `lightThemeLabel` |
| `hi` | Hindi | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `bn` | Bengali | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `te` | Telugu | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `mr` | Marathi | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ta` | Tamil | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ur` | Urdu | Yes | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `gu` | Gujarati | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `kn` | Kannada | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ml` | Malayalam | No | 31 | 37 | **83%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `or` | Odia | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `pa` | Punjabi | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `as` | Assamese | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `mai` | Maithili | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sa` | Sanskrit | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `ne` | Nepali | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `kok` | Konkani | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sd` | Sindhi | Yes | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `doi` | Dogri | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `mni` | Manipuri (Meitei) | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `brx` | Bodo | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sat` | Santhali | No | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `ks` | Kashmiri | Yes | 32 | 37 | **86%** | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |

## Notes
- Technical acronyms (`UPI/QR`, `OCR`, `Apps/APK`, `Email`, `SIM-Swap`) intentionally remain in standard Latin notation so banking/security terminology stays unambiguous across Indian locales.
- Missing keys always fall back cleanly to English via `AppStrings` default parameters (never blank, never raw keys, never crash).
- RTL layout direction (`LayoutDirection.Rtl`) is strictly enabled for **Urdu (`ur`)**, **Sindhi (`sd`)**, and **Kashmiri (`ks`)**.
- Hardcoded UI `Text("...")` audit found **160** secondary labels/hints remaining outside the 37-key catalog; they were left out of this round to avoid unverified machine translations in safety-critical text and are documented transparently as deferred.
