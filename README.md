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
- Screen-awake & volume-key hands-free mode
- Stitch Spacing Calculator & Gauge Swatch Converter
- Glance Home Screen Widget

### Pro Tier (Testable via Free ↔ Pro Preview)
- Row-by-Row Pattern Notes & Milestone Alerts
- Offline Yarn Stash Inventory & Yardage Estimator
- Printable Project Card PDF/JSON Backup
- AI Pattern & Yarn-Sub Helper

## Architecture & Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose & Material 3 (Merino Wool Atelier design identity)
- **Persistence**: Room Database & DataStore
- **Widgets**: Glance App Widgets
- **Flavors**: Dual oss (zero trackers) & play (optional Google services) flavors

## Building from Source
`ash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
`

## License
Apache License 2.0 - see [LICENSE](LICENSE) for details.
