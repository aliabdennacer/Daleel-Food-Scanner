# Daleel — دليل

Scan a food or cosmetic product and see how it affects your health. A Yuka-style
Android app, in English and Arabic.

## What it does

- **Barcode scanning** with the camera (on-device, ML Kit), plus manual entry.
- **Food score out of 100**: nutrition 60%, additives 30%, organic 10%.
  A high-risk additive caps the score at 49.
  - Negatives and positives: sugar, salt, saturated fat, calories, fibre, protein.
  - Additives with risk levels and a short reason.
  - **Halal check**: flags gelatin, pork, alcohol, carmine (E120) and similar
    ingredients to double-check. It is not a halal certification.
- **Cosmetic score out of 100**, based on the riskiest ingredients
  (e.g. parabens, formaldehyde releasers, strong allergens), riskiest first.
- **History** of your scans with your average score and Food / Cosmetics filters.
- **English and Arabic** (right-to-left). The app follows the phone's language,
  or set it per app in Android Settings → Apps → Daleel → Language.

Score levels: 75–100 Excellent · 50–74 Good · 25–49 Poor · 0–24 Bad.

## Install the app on your phone

1. Open the repo's **Releases** page on your Android phone and open **Daleel – latest build**.
2. Download **Daleel-debug.apk** and open it.
3. If asked, allow your browser to "Install unknown apps", then tap **Install**.

Every push to `main` builds a fresh APK automatically (see the **Actions** tab).

## Product data

Products come from the free, open databases
[Open Food Facts](https://world.openfoodfacts.org) and
[Open Beauty Facts](https://world.openbeautyfacts.org) (ODbL licence).
If a product is missing, it can be added there and Daleel will find it.

## How risk ratings are decided

The additive and ingredient ratings in
`app/src/main/java/com/daleel/scanner/domain/RiskData.kt` were reviewed by AI
on 10 December 2026 against official sources: EFSA opinions, IARC Monographs,
EU food-additive and cosmetics regulations (with SCCS opinions), EU REACH
restrictions and FDA decisions. Every entry names its source, and the app shows
it under each additive and ingredient.

The same rule is used for every entry:

| Rating | When |
|---|---|
| **High** | Banned or withdrawn by the EU or FDA for health reasons; IARC Group 1 or 2A; EU CMR 1A/1B; or releases a Group 1 carcinogen |
| **Moderate** | Allowed but with a mandatory warning, a health-based restriction or partial ban, IARC Group 2B, or consistent signals from large human studies |
| **Low** | Allowed and judged safe within limits by EFSA / SCCS; minor issues such as allergy or a laxative effect |
| **Safe** | No concern identified (anything not listed) |

Re-run the review when regulators publish new opinions. Daleel gives general
information, not medical advice.

## Tech

Kotlin · Jetpack Compose · Material 3 · CameraX · ML Kit barcode scanning ·
OkHttp · kotlinx.serialization · Coil. Min Android 8.0 (API 26).

```
app/src/main/java/com/daleel/scanner/
  data/      product lookup (Open Food/Beauty Facts) and scan history
  domain/    scoring, risk lists, halal check (plain Kotlin, unit-tested)
  ui/        Scan, Result and History screens
```

Build locally with Android Studio, or run `./gradlew assembleDebug`.
Run the scoring tests with `./gradlew testDebugUnitTest`.
