# StitchTally

Offline knitting & crochet row counter, repeat tracker, gauge calculator, and yarn stash inventory. 100% open-source and privacy-first.

## Badges
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![F-Droid](https://img.shields.io/badge/F-Droid-blueviolet.svg)](https://f-droid.org)

## Features
### Free Tier
- Unlimited offline projects & repeat counters
- Giant Tactile Stitch-Tap Ring with haptics & undo
- Linked repeat counters for complex patterns
- Screen-awake & volume-key hands-free mode
- Stitch Spacing Calculator & Gauge Swatch Converter
- Glance Home Screen Widget & App Shortcuts
- JSON Backup & Import

### Pro Tier
- Row-by-Row Pattern Notes & Milestone Alerts
- Yarn Stash & Dye-Lot Vault
- Yarn Substitution Estimator & Yardage Calculator
- Printable PDF Project Cards
- AI Pattern & Yarn-Sub Helper

## Architecture & Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose & Material 3 (Merino Wool Atelier design identity)
- **Persistence**: Room Database & DataStore
- **Widgets**: Glance App Widgets
- **Flavors**: Dual `foss` (100% offline/F-Droid with zero trackers) & `play` (with optional Google Sign-In/Email Cloud Sync isolated to StitchTally's tenant & database + Gemini AI fallback)

## Building from Source
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## License
Apache License 2.0 - see [LICENSE](LICENSE) for details.
