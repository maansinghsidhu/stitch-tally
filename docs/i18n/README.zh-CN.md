# StitchTally

离线棒针与钩针行数计数器、花样循环追踪器、织片密度计算器与毛线库存台账。100% 开源且以隐私为先。

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## 徽章
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## 功能亮点
### 免费版
- 无限离线编织项目与花样循环计数器
- 配备触感反馈与撤销功能的超大触感针目圆环
- 适用于复杂图解的联动循环计数器
- 屏幕常亮与音量键免提计数模式
- 均匀加减针间距计算器与织片密度换算器
- Glance 桌面小组件与应用快捷方式
- JSON 备份与导入

### Pro 版
- 逐行图解笔记与节点提醒
- 毛线库存与染缸批号保险库
- 换线估算器与用线长度计算器
- 可打印 PDF 项目卡
- AI 图解与换线助手

## 架构与技术栈
- **语言**：Kotlin
- **UI**：Jetpack Compose & Material 3（Merino Wool Atelier 设计风格）
- **持久化**：Room Database & DataStore
- **小组件**：Glance App Widgets
- **风味构建**：双风味 `foss`（100% 离线 / F-Droid 零追踪器）与 `play`（可选 Google 登录/邮箱云同步，隔离在 StitchTally 专属租户与数据库 + Gemini AI 辅助）

## 从源码构建
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## 开源协议
Apache License 2.0 - 详情请参阅 [LICENSE](../../LICENSE)。
