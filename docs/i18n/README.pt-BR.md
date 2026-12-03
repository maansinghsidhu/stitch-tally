# StitchTally

Contador de carreiras offline para tricô e crochê, rastreador de repetições, calculadora de amostra e inventário de fios. 100% código aberto e foco total em privacidade.

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## Selos
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## Recursos
### Plano Grátis
- Projetos offline e contadores de repetições ilimitados
- Anel Tátil gigante de contagem com resposta tátil e desfazer
- Contadores de repetições vinculados para receitas complexas
- Modo mãos livres com tela ligada e teclas de volume
- Calculadora de espaçamento de pontos e conversor de amostra
- Widget Glance na tela inicial e atalhos do app
- Backup e importação em JSON

### Plano Pro
- Notas de receita carreira por carreira e alertas de marcos
- Estoque de fios e cofre de lotes de tingimento
- Estimador de substituição de fios e calculadora de metragem
- Fichas de Projeto imprimíveis em PDF
- Assistente de IA para receitas e substituição de fios

## Arquitetura e Stack
- **Linguagem**: Kotlin
- **UI**: Jetpack Compose e Material 3 (identidade visual Merino Wool Atelier)
- **Persistência**: Room Database e DataStore
- **Widgets**: Glance App Widgets
- **Variantes**: Dual `foss` (100% offline/F-Droid com zero rastreadores) e `play` (com login Google/E-mail opcional isolado ao tenant e banco de dados do StitchTally + fallback Gemini AI)

## Compilando do código-fonte
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## Licença
Apache License 2.0 - veja [LICENSE](../../LICENSE) para detalhes.
