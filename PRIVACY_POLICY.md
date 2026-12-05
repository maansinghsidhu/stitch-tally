# StitchTally — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.stitchtally` (Google Play) · `io.appfactory.stitchtally` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Crafting Data First
Your knitting and crochet projects, linked repeat counters, row milestones, gauge calculations, and yarn stash inventory run **100% on your device** using local Room and DataStore storage.

## 2. Zero Ads & Zero Trackers
StitchTally contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) contains **zero cloud SDKs and zero network telemetry**. All projects, counters, and JSON/PDF exports stay strictly on your device unless you explicitly share an exported file via Android Share.

## 4. Optional Cloud Sync & AI Helper (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build:
- Authentication is isolated to StitchTally's dedicated Identity Platform tenant (`stitch-tally-bsqw3`).
- Cloud backup snapshots are stored exclusively under your UID in StitchTally's isolated Firestore database (`stitch-tally`).
- The AI Pattern & Yarn-Sub Helper only sends your optional shaping or yarn question when you explicitly tap an advice button.
- You can log out or permanently delete your cloud account and cloud backups anytime from **Settings**.

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export all projects, counters, milestones, and yarn stash as portable JSON directly from **Settings**.
- Export printable Project Card PDFs via Android Share Sheet.
- Clear temporary export cache with one tap.
- Delete individual projects or permanently delete your cloud account anytime inside the app.
