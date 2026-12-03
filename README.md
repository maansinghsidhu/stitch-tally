# StitchTally

![StitchTally Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="stitch-tally screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="stitch-tally screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="stitch-tally screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="stitch-tally screenshot 4" /> |
<!-- SCREENSHOTS:END -->

Offline knitting & crochet row counter, repeat tracker, gauge calculator, and yarn stash inventory. 100% open-source and privacy-first.

- **App Page & Privacy Policy**: [Northfield Software — StitchTally](https://maansinghsidhu.github.io/northfield-software-ltd/apps/stitch-tally.html)
- **Downloads**: [GitHub Releases](https://github.com/maansinghsidhu/stitch-tally/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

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
