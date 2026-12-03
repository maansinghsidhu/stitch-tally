# StitchTally

Offline-Reihenzähler für Stricken & Häkeln, Mustersatz-Tracker, Maschenproben-Rechner und Wollvorrats-Inventar. 100% Open Source und datenschutzorientiert.

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Badges
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Funktionen
### Gratis-Tarif
- Unbegrenzte Offline-Projekte & Wiederholungszähler
- Großer taktiler Maschen-Tippring mit Haptik & Rückgängig
- Verknüpfte Mustersatzzähler für komplexe Anleitungen
- Freihand-Modus mit Wachbleiben & Lautstärketasten-Zählung
- Maschenverteilungs-Rechner & Maschenproben-Umrechner
- Glance Startbildschirm-Widget & App-Verknüpfungen
- JSON-Backup & Import

### Pro-Tarif
- Reihenweise Anleitungsnotizen & Meilenstein-Erinnerungen
- Wollvorrat & Farbpartien-Tresor
- Garnersatz-Schätzer & Lauflängen-Rechner
- Druckbare PDF-Projektkarten
- KI-Muster- & Garnersatz-Helfer

## Architektur & Tech-Stack
- **Sprache**: Kotlin
- **UI**: Jetpack Compose & Material 3 (Merino Wool Atelier Design-Identität)
- **Persistenz**: Room Database & DataStore
- **Widgets**: Glance App Widgets
- **Flavors**: Dual `foss` (100% Offline/F-Droid ohne Tracker) & `play` (mit optionalem Google-Login/E-Mail-Cloud-Sync isoliert auf StitchTallys Tenant & Datenbank + Gemini AI Fallback)

## Aus dem Quellcode kompilieren
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Lizenz
Apache License 2.0 - Details siehe [LICENSE](../../LICENSE).
