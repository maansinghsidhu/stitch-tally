# StitchTally

Çevrimdışı şiş ve tığ işi sıra sayacı, tekrar takipçisi, ölçü hesaplayıcı ve iplik deposu envanteri. %100 açık kaynaklı ve gizlilik öncelikli.

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

## Rozetler
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Özellikler
### Ücretsiz Katman
- Sınırsız çevrimdışı proje ve tekrar sayacı
- Dokunsal geri bildirim ve geri al destekli dev İlmek Halkası
- Karmaşık modeller için bağlı tekrar sayaçları
- Ekranı açık tutma ve ses tuşlarıyla eller serbest mod
- İlmek Aralığı Hesaplayıcı ve Ölçü Dönüştürücü
- Glance Ana Ekran Widget'ı ve Uygulama Kısayolları
- JSON Yedekleme ve İçe Aktarma

### Pro Katman
- Sıra Sıra Model Notları ve Dönüm Noktası Uyarıları
- İplik Deposu ve Boya Lotu Kasası
- İplik Değişimi Tahmincisi ve Metraj Hesaplayıcı
- Yazdırılabilir PDF Proje Kartları
- YZ Model ve İplik Değişimi Yardımcısı

## Mimari ve Teknoloji Yığını
- **Dil**: Kotlin
- **Arayüz**: Jetpack Compose ve Material 3 (Merino Wool Atelier tasarım kimliği)
- **Kalıcılık**: Room Database ve DataStore
- **Widget'lar**: Glance App Widgets
- **Sürümler**: Çift `foss` (sıfır izleyiciyle %100 çevrimdışı/F-Droid) ve `play` (StitchTally'nin kendi kiracı ve veritabanına izole isteğe bağlı Google Girişi/E-posta Bulut Eşitleme + Gemini YZ desteğiyle)

## Kaynaktan Derleme
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Lisans
Apache License 2.0 - ayrıntılar için [LICENSE](../../LICENSE) dosyasına bakın.
