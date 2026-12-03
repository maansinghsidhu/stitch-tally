# StitchTally

Penghitung baris rajut & crochet offline, pelacak pengulangan, kalkulator gauge, dan inventaris stok benang. 100% sumber terbuka dan mengutamakan privasi.

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Lencana
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Fitur
### Paket Gratis
- Proyek offline & penghitung pengulangan tanpa batas
- Cincin Ketuk Tusukan Taktil raksasa dengan haptik & urungkan
- Penghitung pengulangan terkait untuk pola kompleks
- Mode layar tetap menyala & hitung bebas genggam via tombol volume
- Kalkulator Jarak Tusukan & Konverter Swatch Gauge
- Widget Layar Utama Glance & Pintasan Aplikasi
- Cadangan & Impor JSON

### Paket Pro
- Catatan Pola Baris-demi-Baris & Peringatan Target
- Stok Benang & Brankas Lot Pewarna
- Estimator Substitusi Benang & Kalkulator Panjang
- Kartu Proyek PDF Siap Cetak
- Pembantu Pola & Sub Benang AI

## Arsitektur & Tumpukan Teknologi
- **Bahasa**: Kotlin
- **UI**: Jetpack Compose & Material 3 (identitas desain Merino Wool Atelier)
- **Persistensi**: Room Database & DataStore
- **Widget**: Glance App Widgets
- **Varian**: Dual `foss` (100% offline/F-Droid tanpa pelacak) & `play` (dengan Sinkronisasi Cloud Google/Email opsional yang terisolasi pada tenant & database StitchTally + cadangan Gemini AI)

## Membangun dari Sumber
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Lisensi
Apache License 2.0 - lihat [LICENSE](../../LICENSE) untuk detailnya.
