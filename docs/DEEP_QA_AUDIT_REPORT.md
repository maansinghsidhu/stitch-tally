# StitchTally — Deep QA, Button, Screenshot & 13-Language Visual Audit Report

- **Repository**: [maansinghsidhu/stitch-tally](https://github.com/maansinghsidhu/stitch-tally)
- **PR**: [#5 — Deep QA: Complete Button Audit, 13-Language Localization & KVM Maestro E2E Sweep](https://github.com/maansinghsidhu/stitch-tally/pull/5)
- **Final E2E + Visual Artifacts Run**: [GitHub Actions Run #47680645223](https://github.com/maansinghsidhu/stitch-tally/actions/runs/47680645223) (**100% Green** — Stage 1 `spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest` + Stage 2 dual-flavor R8 release APKs, FOSS binary purity check, 16 KB alignment, 4/4 Maestro E2E flows, 30 button screenshots, 39 i18n screenshots, Logcat 0-crash gate)
- **Locales Audited**: `en`, `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, `ar`

---

## 1. Bugs & Defects Found and Fixed During Audit

1. **Milestone Alert Banner Dismiss Bug (`CounterViewModel.kt`, `CounterScreen.kt`)**
   - **Root Cause**: Tapping `btn_dismiss_milestone_banner` cleared `milestoneBanner.value = null`, but `CounterScreen.kt` fell back to `state.activeMilestoneBanner ?: state.milestones.firstOrNull { it.triggerRow == activeProject.currentRow && !it.isCompleted }`, immediately re-displaying the banner on the same row.
   - **Fix**: Added `dismissedBannerKey` (per `projectId to currentRow`) in `CounterViewModel.kt`, cleared on row step, undo, project switch, or project deletion, and resolved `activeMilestoneBanner` directly in `CounterViewModel`. Verified via Maestro `assertNotVisible: { id: "milestone_alert_banner" }`.

2. **Hardcoded English Strings in Domain Calculators & AI Heuristic (`StitchSpacingCalculator.kt`, `GaugeAndNeedleCalculator.kt`, `YarnSubstitutionCalculator.kt`, `OfflinePatternAiHeuristic.kt`, `PlatformAiAdvisorRepository.kt`)**
   - **Root Cause**: Spacing validation errors, Gauge needle advice, Size Chart yarn weight hints, Yarn Substitution drape guidance, and Offline AI Helper headlines/instructions/tips/engine summaries were returned as hardcoded English strings.
   - **Fix**: Added structured enum/string-resource mappings (`SpacingErrorType`, `GaugeAdviceType`, `WeightHintKey`, localized `CompatibilityRating` drape guidance) and context-aware localization in `OfflinePatternAiHeuristic` + FOSS/Play `PlatformAiAdvisorRepository` (preserving pure-JVM English defaults when `context == null` for unit tests). Added 53 translated string keys across all 13 `values*/strings.xml` files and expanded `LocalizationTest.kt`.

3. **UI Overflow / Truncation & Chip Clipping Across Long Locales (`ToolsScreen.kt`, `SettingsScreen.kt`, `SubscriptionScreen.kt`, `CounterDialogs.kt`, `values-de`, `values-es`, `values-in`, `values-pt-rBR`)**
   - **Root Cause**: `SegmentedButton` middle tab truncated (`Probe & Größ...` in `de`, `Muestra y tall...` in `es`, `Gauge & Ukur...` in `id`); `SpacingCalculatorSection` hid `Decrease Evenly` off-screen in a single `horizontalScroll` row; `SubscriptionScreen` CTA used `maxLines = 1`; `SettingsScreen` compact action buttons had wide default padding; `values-pt-rBR` had partial English `"Add repetição"`.
   - **Fix**: Switched `SpacingCalculatorSection` chips to `FlowRow` (so all 4 craft + shaping chips remain visible in all 13 locales including RTL `ar`); applied `labelMedium` and tightened `tools_tab_gauge` in `de`/`es`/`in`; changed `SubscriptionScreen` CTA to `maxLines = 2`; tightened `contentPadding` on Settings button rows; fixed `values-pt-rBR` `counter_add_repeat` to `"+ Repetição"`. Visually re-verified in CI run `#47680645223`.

4. **Compose Dialog Semantics for Accessibility & UI Testing (`CounterDialogs.kt`, `SettingsScreen.kt`)**
   - **Root Cause**: `NewProjectDialog`, `AddMilestoneDialog`, and `LanguagePickerDialog` lacked `Modifier.semantics { testTagsAsResourceId = true }`.
   - **Fix**: Added `testTagsAsResourceId = true` and explicit `testTag`s across dialogs, linked counter controls, milestone rows, skein controls, and unit chips.

---

## 2. Button & Feature E2E Verification (`buttons_contact_sheet.png` + `buttons/*.png`)

All 4 Maestro E2E flows passed (`4/4`, `failures="0"`, `379.6s`, 0 fatal crashes in `logcat.txt`):

| Flow | Screenshot(s) | Buttons / Controls Exercised & Real Outcome Verified |
| :--- | :--- | :--- |
| `launch-and-count-rows.yaml` | `btn_01_counter_tip_dismissed.png` .. `btn_06_counter_project_deleted.png` | `btn_dismiss_tip` (hides tip), `chip_keep_awake` (`Awake On` <-> `Awake Off`), `tap_ring_canvas` (`12 -> 13 -> 14`), `btn_undo_row` (`14 -> 13`), `btn_decrement_row` (`13 -> 12`), `btn_linked_inc_1` (`4/8 -> 5/8`), `btn_linked_dec_1` (`5/8 -> 4/8`), `btn_linked_reset_1` (`0/8`), `btn_linked_link_1` (`Auto-linked` <-> `Manual`), `btn_add_linked_counter` + `switch_auto_advance` + `btn_confirm_linked_counter` (`Edge Ribbing` created), `btn_linked_del_3` (deleted), `btn_new_project` + `chip_new_craft_crochet` + `btn_confirm_new_project` (`Mosaic Crochet Blanket` created at Row 0), `chip_project_1` / `chip_project_2` (project switch), `btn_delete_project` + `btn_confirm_delete_project` (restored `Nordic Cable Cardigan`) |
| `linked-repeats-and-spacing-calc.yaml` | `btn_07_tools_spacing_crochet_inc.png` .. `btn_11_tools_gate_to_plans.png` | `nav_tools`, `chip_mode_increase` (`48 sts -> 54 sts`), `chip_spacing_craft_crochet` (`inc`), `chip_mode_decrease` + invalid input `20 / 15` (`spacing_error_result`: `Cannot decrease 15 stitches from 20 (max 10).`), `tools_tab_1`, `input_gauge_swatch_sts` (`22 -> 26`, `Cast On 135 sts · Work 180 rows`), `chip_size_craft_crochet` + `input_size_chart_search` (`H/8` -> `5.0 mm`, `H/8 · UK 6`), `tools_tab_2` -> `btn_unlock_pro_preview` (opens `StitchTally Plans`) |
| `pro-preview-and-yarn-stash.yaml` | `btn_12_pro_subscription_active.png` .. `btn_22_stash_pdf_exported.png` | `nav_settings` -> `btn_open_subscription` -> `btn_subscription_upgrade` (`StitchTally Pro ACTIVE`), `btn_subscription_back`, `nav_counter`, `btn_add_milestone` (`Row 14 · Neckline Shaping`), `tap_ring_canvas` x2 (`milestone_alert_banner` triggered at Row 14), `btn_dismiss_milestone_banner` (banner dismissed), `btn_milestone_toggle_4` & `btn_milestone_del_4`, `nav_tools` -> `tools_tab_2` -> `chip_sub_pat_weight_sport` + `chip_sub_alt_weight_lace` (`Consider Holding Double`), `input_ai_question` (`raglan yoke`), `btn_ai_shaping` & `btn_ai_yarn_sub` (`Consider Holding Double — Buy 7 Skeins`), `nav_stash`, `chip_stash_weight_lace` (empty filter state), `chip_stash_weight_all`, `btn_add_yarn_skein` (`Linen Atelier · Eucalyptus`), `btn_skein_dec_1` / `btn_skein_inc_1` (`4.5 -> 4.0 -> 4.5 / 6.0`), `btn_skein_del_1` + `btn_confirm_delete_skein`, `btn_export_pdf_card` (PDF export & share sheet) |
| `settings-subscription-and-privacy.yaml` | `btn_23_settings_craft_controls.png` .. `btn_30_subscription_downgraded_free.png` | `nav_settings`, `switch_keep_awake`, `switch_volume_keys`, `switch_haptics`, `chip_unit_imperial_in` / `chip_unit_metric_cm`, `chip_theme_dark` / `chip_theme_light`, `switch_dynamic_color`, `card_language_picker` (all 13 languages rendered) + `btn_cancel_language`, `btn_export_json` -> `btn_clear_cache` + `btn_confirm_clear_cache` (`Cleared 1 temporary export file(s)`), `btn_privacy_policy`, `btn_terms_of_service`, `btn_open_licenses` + `btn_close_legal_dialog`, `section_developer_preview` + `pro_preview_switch` (`StitchTally Pro unlocked`), `btn_open_subscription` -> `btn_subscription_downgrade` (`StitchTally Free FREE TIER`) -> `btn_subscription_back` |

---

## 3. 13-Language Emulator Visual Audit (`i18n_contact_sheet.png` + `i18n/*.png`)

Every locale was applied via `adb shell cmd locale set-app-locales io.appfactory.stitchtally --locales "$LOCALE"` on API 33 KVM emulator and captured across **Home (`_01_home.png`)**, **Tools (`_02_tools.png`)**, and **Settings (`_03_settings.png`)** with **0 crashes** in `logcat.txt`:

| Locale | Screenshots | Visual / RTL / Overflow / Translation Verdict |
| :--- | :--- | :--- |
| `en` (English) | `en_01_home.png`, `en_02_tools.png`, `en_03_settings.png` | **PASS** — Clean Merino Atelier layout, zero clipping, all chips & tabs visible. |
| `es` (Spanish) | `es_01_home.png`, `es_02_tools.png`, `es_03_settings.png` | **PASS** — Tab `Muestra/Talla` fits cleanly without ellipsis; `FlowRow` wraps spacing chips cleanly. |
| `pt-BR` (Portuguese BR) | `pt-BR_01_home.png`, `pt-BR_02_tools.png`, `pt-BR_03_settings.png` | **PASS** — Fixed `+ Repetição`; `Amostra e tam.` and `FlowRow` chips fit cleanly. |
| `fr` (French) | `fr_01_home.png`, `fr_02_tools.png`, `fr_03_settings.png` | **PASS** — `Répartition / Échantillon / IA & subst.` and `Augmenter/Diminuer régulièrement` chips fit cleanly. |
| `de` (German) | `de_01_home.png`, `de_02_tools.png`, `de_03_settings.png` | **PASS** — `Probe & Maße` fits without ellipsis; long German labels (`Handarbeits-Steuerung`, `Gleichmäßig abnehmen`) wrap cleanly with zero clipping. |
| `it` (Italian) | `it_01_home.png`, `it_02_tools.png`, `it_03_settings.png` | **PASS** — Clean alignment across `Contagiri`, `Calcolatori Atelier`, `Impostazioni Atelier`. |
| `ja` (Japanese) | `ja_01_home.png`, `ja_02_tools.png`, `ja_03_settings.png` | **PASS** — Crisp CJK glyphs (`ステッチタリー`, `アトリエ計算機`, `アトリエ設定`), zero clipping. |
| `ko` (Korean) | `ko_01_home.png`, `ko_02_tools.png`, `ko_03_settings.png` | **PASS** — Crisp Hangul rendering (`스티치탤리`, `아틀리에 계산기`, `아틀리에 설정`), clean spacing. |
| `zh-CN` (Simplified Chinese) | `zh-CN_01_home.png`, `zh-CN_02_tools.png`, `zh-CN_03_settings.png` | **PASS** — Crisp Simplified Chinese rendering (`织行计`, `工坊计算器`, `工坊设置`), clean chips and nav labels. |
| `hi` (Hindi) | `hi_01_home.png`, `hi_02_tools.png`, `hi_03_settings.png` | **PASS** — Crisp Devanagari rendering (`स्टिचटैली`, `एटेलियर कैलकुलेटर`, `एटेलियर सेटिंग्स`), zero clipping. |
| `id` (Indonesian) | `id_01_home.png`, `id_02_tools.png`, `id_03_settings.png` | **PASS** — `Gauge & Ukur` and `AI & Pengganti` fit cleanly; `FlowRow` displays all 4 shaping chips cleanly. |
| `tr` (Turkish) | `tr_01_home.png`, `tr_02_tools.png`, `tr_03_settings.png` | **PASS** — Crisp Turkish diacritics (`Şiş Örgü`, `Atölye Hesaplayıcıları`, `Çevrimdışı Atölye`), zero clipping. |
| `ar` (Arabic RTL) | `ar_01_home.png`, `ar_02_tools.png`, `ar_03_settings.png` | **PASS** — Full RTL mirroring verified: bottom bar reversed (`العداد` right -> `الإعدادات` left), Undo arrow mirrored, toggles aligned left, `FlowRow` chips right-aligned, `StitchSpacingStrip` mirrored RTL, Arabic-Indic numerals rendered cleanly. |
