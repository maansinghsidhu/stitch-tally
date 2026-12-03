# StitchTally

Contador de filas sin conexión para tejido a dos agujas y ganchillo, rastreador de repeticiones, calculadora de muestra e inventario de lanas. 100% código abierto y centrado en la privacidad.

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Insignias
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Funciones
### Nivel Gratis
- Proyectos y contadores de repeticiones ilimitados sin conexión
- Anillo táctil gigante de conteo con vibración háptica y deshacer
- Contadores de repetición vinculados para patrones complejos
- Modo manos libres con pantalla encendida y botones de volumen
- Calculadora de espaciado de puntos y conversor de muestras
- Widget Glance de pantalla de inicio y accesos directos de la app
- Copia de seguridad e importación en JSON

### Nivel Pro
- Notas de patrón fila por fila y alertas de hitos
- Reserva de lanas y archivo de lotes de tinte
- Estimador de sustitución de lanas y calculadora de metraje
- Fichas de Proyecto imprimibles en PDF
- Asistente IA de patrones y sustitución de lanas

## Arquitectura y Stack Tecnológico
- **Lenguaje**: Kotlin
- **UI**: Jetpack Compose y Material 3 (identidad visual Merino Wool Atelier)
- **Persistencia**: Room Database y DataStore
- **Widgets**: Glance App Widgets
- **Variantes**: Dual `foss` (100% offline/F-Droid con cero rastreadores) y `play` (con inicio de sesión Google/Correo opcional en la nube aislado al tenant y base de datos de StitchTally + respaldo Gemini AI)

## Compilar desde el código fuente
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Licencia
Apache License 2.0 - consulta [LICENSE](../../LICENSE) para más detalles.
