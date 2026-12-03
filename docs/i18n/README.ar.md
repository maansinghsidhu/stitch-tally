# StitchTally

عداد صفوف للتريكو والكروشيه دون اتصال، متتبع تكرارات، حاسبة قياس الشد، ومخزون خيوط. مفتوح المصدر 100% ويضع الخصوصية أولًا.

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

## الشارات
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## المزايا
### الخطة المجانية
- مشاريع وعدادات تكرار غير محدودة دون اتصال
- حلقة نقر لمسية كبيرة للغرز مع اهتزاز وتراجع
- عدادات تكرار مرتبطة للباترونات المعقدة
- وضع إبقاء الشاشة مضاءة والعدّ بأزرار الصوت دون لمس
- حاسبة توزيع الغرز ومحول عينة الشد
- ودجت Glance للشاشة الرئيسية واختصارات التطبيق
- النسخ الاحتياطي والاستيراد بصيغة JSON

### خطة Pro
- ملاحظات الباترون صفًا بصف وتنبيهات المحطات
- مخزون الخيوط وخزينة أرقام الصبغة
- مقدّر استبدال الخيوط وحاسبة الطول
- بطاقات مشاريع PDF قابلة للطباعة
- مساعد الذكاء الاصطناعي للباترون واستبدال الخيوط

## البنية والتقنيات المستخدمة
- **اللغة**: Kotlin
- **واجهة المستخدم**: Jetpack Compose و Material 3 (هوية تصميم Merino Wool Atelier)
- **التخزين**: Room Database و DataStore
- **الودجت**: Glance App Widgets
- **الإصدارات**: نكهتان منفصلتان `foss` (دون اتصال 100% لـ F-Droid بصفر متتبعات) و `play` (مع تسجيل دخول اختياري عبر Google/البريد ومزامنة سحابية معزولة في مستأجر وقاعدة بيانات StitchTally + دعم Gemini AI)

## البناء من المصدر
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## الترخيص
رخصة Apache 2.0 - راجع ملف [LICENSE](../../LICENSE) للتفاصيل.
