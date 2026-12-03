# StitchTally

ऑफ़लाइन सलाई और क्रोशिया पंक्ति काउंटर, रिपीट ट्रैकर, गेज कैलकुलेटर और ऊन संग्रह इन्वेंटरी। 100% ओपन-सोर्स और गोपनीयता-प्रथम।

> **भाषाएं:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## बैज
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## विशेषताएं
### मुफ़्त टियर
- असीमित ऑफ़लाइन प्रोजेक्ट और रिपीट काउंटर
- हैप्टिक्स और अनडू के साथ विशाल टैक्टाइल स्टिच-टैप रिंग
- जटिल पैटर्न के लिए लिंक्ड रिपीट काउंटर
- स्क्रीन-अवेक और वॉल्यूम-कुंजी हैंड्स-फ़्री मोड
- स्टिच स्पेसिंग कैलकुलेटर और गेज स्वैच कन्वर्टर
- Glance होम स्क्रीन विजेट और ऐप शॉर्टकट
- JSON बैकअप और इम्पोर्ट

### Pro टियर
- पंक्ति-दर-पंक्ति पैटर्न नोट्स और माइलस्टोन अलर्ट
- ऊन संग्रह और डाई-लॉट वॉल्ट
- ऊन विकल्प अनुमानक और लंबाई कैलकुलेटर
- प्रिंटेबल PDF प्रोजेक्ट कार्ड
- AI पैटर्न और ऊन-विकल्प सहायक

## आर्किटेक्चर और टेक स्टैक
- **भाषा**: Kotlin
- **UI**: Jetpack Compose और Material 3 (Merino Wool Atelier डिज़ाइन पहचान)
- **स्टोरेज**: Room Database और DataStore
- **विजेट**: Glance App Widgets
- **फ़्लेवर**: डुअल `foss` (शून्य ट्रैकर के साथ 100% ऑफ़लाइन/F-Droid) और `play` (StitchTally के अलग टेनेंट व डेटाबेस में वैकल्पिक Google साइन-इन/ईमेल क्लाउड सिंक + Gemini AI फ़ॉलबैक के साथ)

## सोर्स से बिल्ड करें
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## लाइसेंस
Apache License 2.0 - विवरण के लिए [LICENSE](../../LICENSE) देखें।
