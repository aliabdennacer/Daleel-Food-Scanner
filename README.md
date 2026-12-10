<p align="center">
  <img src="docs/images/banner.svg" alt="Daleel — scan food and cosmetics, know what's inside" width="100%">
</p>

<p align="center">
  <a href="https://github.com/aliabdennacer/Daleel-Food-Scanner/actions/workflows/android.yml"><img src="https://github.com/aliabdennacer/Daleel-Food-Scanner/actions/workflows/android.yml/badge.svg" alt="Build"></a>
  <a href="https://github.com/aliabdennacer/Daleel-Food-Scanner/releases/tag/latest"><img src="https://img.shields.io/badge/Download-APK-0F6B4B?logo=android&logoColor=white" alt="Download APK"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Languages-English%20%7C%20%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9-14201A" alt="English and Arabic">
</p>

<p align="center">
  <b>Daleel</b> (دليل, “guide”) is an Android app that scans the barcode of a food or cosmetic product<br>
  and tells you, in seconds, how it affects your health — in English or Arabic.
</p>

<p align="center">
  <a href="https://github.com/aliabdennacer/Daleel-Food-Scanner/releases/tag/latest"><b>Download the APK</b></a> ·
  <a href="#features">Features</a> ·
  <a href="#how-scores-work">How scores work</a> ·
  <a href="#build-from-source">Build from source</a> ·
  <a href="#roadmap">Roadmap</a>
</p>

<br>

<p align="center">
  <img src="docs/images/screens.svg" alt="Daleel screens: scan, food score, cosmetic score and history" width="100%">
</p>

## Features

| | |
|---|---|
| **Instant barcode scan**<br>On-device scanning with CameraX and ML Kit. No account needed. Type the barcode by hand if the label is damaged. | **Food score out of 100**<br>Sugar, salt, saturated fat, calories, fibre and protein, plus every additive with its risk level and reason. |
| **Cosmetic score out of 100**<br>Each ingredient rated from Safe to High, riskiest first, with the official source behind the rating. | **Halal check**<br>Flags gelatin, pork, alcohol, carmine (E120) and other ingredients to double-check. Not a certification. |
| **Photograph the label**<br>Product not in the database? Snap the ingredients and nutrition table. Text is read on the phone, you check it, and Daleel scores it. | **Works offline for your own products**<br>Products you add by photo are saved on your phone and open from History, even without internet. |
| **Snap the product with AI**<br>No barcode? Photograph the pack and Google Gemini identifies it and lists its ingredients. Daleel scores it with its own rules and marks it as an AI estimate. | **Free AI, your own key**<br>Uses Gemini's free tier. Add a free key from Google AI Studio in Settings; it stays on your phone. |
| **English and Arabic**<br>Full right-to-left layout. Follows the phone's language, or set it per app in Android settings. | **Scan history**<br>Your average score, Food / Cosmetics filters and every product you've scanned, kept on your phone. |

## How scores work

<p>
  <img src="https://img.shields.io/badge/75%E2%80%93100-Excellent-1E8E4E" alt="75 to 100: Excellent">
  <img src="https://img.shields.io/badge/50%E2%80%9374-Good-6DBE45" alt="50 to 74: Good">
  <img src="https://img.shields.io/badge/25%E2%80%9349-Poor-F08A24" alt="25 to 49: Poor">
  <img src="https://img.shields.io/badge/0%E2%80%9324-Bad-D63B2F" alt="0 to 24: Bad">
</p>

**Food** — nutrition 60%, additives 30%, organic 10%. Nutrition uses the official Nutri-Score grade when
the database has one. A single high-risk additive caps the score at 49.

**Cosmetics** — the score depends on the riskiest ingredients: any high-risk ingredient puts the product
in *Bad*, moderate ones in *Poor*, and so on.

### Risk ratings

Every additive and cosmetic ingredient rating was reviewed on 10 December 2026 against official sources —
EFSA opinions, IARC Monographs, EU food and cosmetics regulations (with SCCS opinions), EU REACH
restrictions and FDA decisions. Each entry names its source, and the app shows it under every item.

| Rating | When |
|---|---|
| **High** | Banned or withdrawn by the EU or FDA for health reasons · IARC Group 1 or 2A · EU CMR 1A/1B · releases a Group 1 carcinogen |
| **Moderate** | Allowed but with a mandatory warning, a health-based limit or partial ban · IARC Group 2B · consistent signals from large human studies |
| **Low** | Allowed and judged safe within limits by EFSA / SCCS · minor issues such as allergy or a laxative effect |
| **Safe** | No concern identified (anything not listed) |

The full list lives in [`RiskData.kt`](app/src/main/java/com/daleel/scanner/domain/RiskData.kt).

## Install

1. On your Android phone, open the [latest build](https://github.com/aliabdennacer/Daleel-Food-Scanner/releases/tag/latest).
2. Download **Daleel-debug.apk** and open it.
3. If asked, allow your browser to *install unknown apps*, then tap **Install**.

Every push to `main` builds and publishes a fresh APK automatically.

## AI product photos (optional)

1. Go to [aistudio.google.com/apikey](https://aistudio.google.com/apikey), sign in with Google and tap **Create API key**. It's free, no billing needed.
2. In Daleel, open **Settings**, paste the key and tap **Save**.
3. On the Scan screen, tap **No barcode? Snap the product**.

The key is stored only on your phone. On Gemini's free tier, Google may use the photos you send to improve its products.
AI results are estimates: the app says whether Gemini read the label, recognised the product, or used typical ingredients.

## Build from source

Requirements: Android Studio (Ladybug or newer) or JDK 17 with the Android SDK.

```bash
git clone https://github.com/aliabdennacer/Daleel-Food-Scanner.git
cd Daleel-Food-Scanner
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # scoring and risk-rating tests
```

## Tech stack

| Area | Choice |
|---|---|
| Language & UI | Kotlin 2.0 · Jetpack Compose · Material 3 |
| Camera & scanning | CameraX · ML Kit barcode scanning and text recognition (on-device) |
| Data | Open Food Facts & Open Beauty Facts APIs · OkHttp · kotlinx.serialization |
| AI | Google Gemini API (free tier) for product photos, user's own key |
| Images | Coil |
| CI | GitHub Actions — tests, APK build, automatic release |

```
app/src/main/java/com/daleel/scanner/
├── data/      product lookup (Open Food / Beauty Facts) and scan history
├── domain/    scoring, risk ratings, halal check — plain Kotlin, unit-tested
└── ui/        Scan, Result and History screens, theme, components
```

## Roadmap

- [x] Barcode scanning for food and cosmetics
- [x] Food and cosmetic scores with sourced risk ratings
- [x] Halal check
- [x] English and Arabic (RTL)
- [x] Photograph the label when a product isn't in the database (on-device text reading)
- [x] Snap a product with AI (Gemini free tier)
- [ ] Healthier alternatives in the same category
- [ ] Personal profile: allergies, diet, pregnancy, sensitive skin
- [ ] Search by name and compare two products
- [ ] Google Play release

## Data & credits

Product data comes from [Open Food Facts](https://world.openfoodfacts.org) and
[Open Beauty Facts](https://world.openbeautyfacts.org), free and open databases available under the
[Open Database License](https://opendatacommons.org/licenses/odbl/1-0/). If a product is missing,
anyone can add it there and Daleel will find it.

## Disclaimer

Daleel gives general information to help you compare products. It is not medical or nutritional advice,
and the halal check is not a halal certification.

---

<p align="center">
  Designed and built by <a href="https://www.linkedin.com/in/aliabdennacer">Ali Abdennacer</a> ·
  <a href="https://www.behance.net/aliabdennacer">Behance</a>
</p>
