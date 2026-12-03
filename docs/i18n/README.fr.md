# StitchTally

Compteur de rangs hors ligne pour tricot et crochet, suivi des répétitions, calculateur d'échantillon et inventaire de laine. 100% open source et respectueux de la vie privée.

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Badges
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Fonctionnalités
### Offre Gratuite
- Projets et compteurs de répétitions hors ligne illimités
- Anneau Tactile géant de comptage avec retour haptique et annulation
- Compteurs de répétitions liés pour les patrons complexes
- Mode mains libres écran allumé et touches de volume
- Calculateur de répartition de mailles et convertisseur d'échantillon
- Widget Glance d'écran d'accueil et raccourcis d'application
- Sauvegarde et importation JSON

### Offre Pro
- Notes de patron rang par rang et alertes d'étapes
- Stock de laine et coffre des bains de teinture
- Estimateur de substitution de laine et calculateur de métrage
- Fiches Projet imprimables en PDF
- Assistant IA pour patrons et remplacement de laine

## Architecture & Stack Technique
- **Langage** : Kotlin
- **Interface** : Jetpack Compose & Material 3 (identité visuelle Merino Wool Atelier)
- **Persistance** : Room Database & DataStore
- **Widgets** : Glance App Widgets
- **Variantes** : Double `foss` (100% hors ligne / F-Droid sans traceur) et `play` (avec connexion Google/E-mail optionnelle isolée sur le tenant et la base StitchTally + repli Gemini AI)

## Compiler depuis les sources
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Licence
Apache License 2.0 - voir [LICENSE](../../LICENSE) pour plus de détails.
