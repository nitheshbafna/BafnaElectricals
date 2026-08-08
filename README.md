# StockFlow

Fully offline Android stock-management app with on-device OCR.

- **Offline only** — no network permission is declared; all data lives in a local Room database (`stockflow.db`) and OCR uses the bundled ML Kit model shipped inside the APK.
- **Fast entry** — add a single item, scan a printed/handwritten list with the camera, or paste a whole list as text; parsed rows are editable before saving.
- **Search** — instant search across name, SKU, location and notes.
- **Stock keeping** — +/- adjustments straight from the list, low-stock flagging, and a movement log per item.

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug          # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # unit tests (text parser)
./gradlew lintDebug              # Android lint
```

Requires JDK 17, Android SDK platform 34 and build-tools 34.0.0.

## Bulk / OCR input format

One item per line; the parser accepts any mix of these:

```
12 x Bolt M8 @ 4.50
Paint tin white x3
SKU-201 Paint tin 3
Copper pipe 6 12.75
Hammer
```

A decimal number is read as a price, a bare integer as a quantity, an uppercase alphanumeric token with a separator as a SKU. Saving merges rows into existing items by SKU (or name) and creates the rest.
