# StitchTally

Contagiri offline per lavoro a maglia e uncinetto, tracciamento ripetizioni, calcolatore di campione e inventario filati. 100% open source e attento alla privacy.

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Badge
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Funzionalità
### Piano Gratis
- Progetti offline e contatori di ripetizioni illimitati
- Grande Anello Tattile per contare i punti con feedback aptico e Annulla
- Contatori collegati per schemi complessi
- Modalità a mani libere con schermo attivo e tasti volume
- Calcolatore distribuzione maglie e convertitore campione
- Widget Glance nella schermata home e scorciatoie app
- Backup e importazione JSON

### Piano Pro
- Note di lavorazione giro per giro e avvisi di tappa
- Scorta filati e archivio bagni di tintura
- Stimatore sostituzione filati e calcolatore metraggio
- Schede Progetto stampabili in PDF
- Assistente IA per schemi e sostituzione filati

## Architettura & Stack Tecnico
- **Linguaggio**: Kotlin
- **UI**: Jetpack Compose & Material 3 (identità visiva Merino Wool Atelier)
- **Persistenza**: Room Database & DataStore
- **Widget**: Glance App Widgets
- **Varianti**: Doppio flavor `foss` (100% offline/F-Droid senza tracker) e `play` (con accesso Google/Email opzionale isolato al tenant e database di StitchTally + fallback Gemini AI)

## Compilazione da sorgente
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Licenza
Apache License 2.0 - vedi [LICENSE](../../LICENSE) per i dettagli.
