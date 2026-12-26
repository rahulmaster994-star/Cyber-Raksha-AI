# Cyber Raksha AI — 24-Language Coverage Report (v1.0.3)

Generated against `AppStringsCatalog.kt` (37 core keys) and `AppStringsExtra.kt` (25 extended OTP, Auth, Settings, Alerts, and Accessibility keys) — **62 catalog keys total × 24 languages**.

| Code | Language | RTL | Core Keys (37) | Extended Keys (25) | Combined Catalog (62) | Core Exceptions (Acronyms) |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `en` | English | No | 37/37 (100%) | **25/25 (100%)** | **62/62 (100%)** | None |
| `hi-Latn` | Hinglish | No | 30/37 (81%) | **25/25 (100%)** | 55/62 (89%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap`, `lightThemeLabel` |
| `hi` | Hindi | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `bn` | Bengali | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `te` | Telugu | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `mr` | Marathi | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ta` | Tamil | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ur` | Urdu | Yes | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `gu` | Gujarati | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `kn` | Kannada | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `ml` | Malayalam | No | 31/37 (83%) | **25/25 (100%)** | 56/62 (90%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSettings`, `tabSimSwap` |
| `or` | Odia | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `pa` | Punjabi | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `as` | Assamese | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `mai` | Maithili | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sa` | Sanskrit | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `ne` | Nepali | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `kok` | Konkani | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sd` | Sindhi | Yes | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `doi` | Dogri | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `mni` | Manipuri (Meitei) | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `brx` | Bodo | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `sat` | Santhali | No | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |
| `ks` | Kashmiri | Yes | 32/37 (86%) | **25/25 (100%)** | 57/62 (92%) | `tabUpiQr`, `tabOcr`, `tabAppsApk`, `tabEmail`, `tabSimSwap` |

## Audit Status (`scripts/audit_hardcoded_strings.ps1`)
- Reduced from **193** → **172** hardcoded UI lines (`MobileOtpDialog.kt`, `AlertsScreen.kt`, and `ThreatHistoryScreen.kt` are now at **0** hardcoded UI strings).
- Remaining **172** secondary labels/descriptions (mostly detailed helper text and input hints in `SafetyToolkitScreen.kt`, `SettingsScreen.kt`, `KeypadProtectionScreen.kt`, `WebProtectionScreen.kt`, `ComplaintAssistantScreen.kt`, `DashboardScreen.kt`, `CallProtectionScreen.kt`, `SmsProtectionScreen.kt`, `AuthScreen.kt`) still fall back safely to English.

## Translation-Quality Warning
> AI/machine-assisted translations at 24-language scale will contain phrasing errors—especially in **Maithili, Dogri, Bodo, Santhali, Konkani, Manipuri, Kashmiri, and Sanskrit**. Native-speaker review is recommended before marketing "full support" for those languages.
