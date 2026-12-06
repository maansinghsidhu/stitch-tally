# StitchTally — Complete Button, Feature & Screen Audit Matrix

**App**: StitchTally (`io.appfactory.stitchtally` FOSS / `com.stitchtally` Play)  
**Audit Scope**: Every navigation tab, modal route, dialog, chip, toggle, text input, button, and native Android superpower across `src/main/`, `src/foss/`, and `src/play/`.

---

## 1. Global Bottom Navigation Bar (`AppRoot.kt`)

| Control / `testTag` | Screen | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `nav_counter` | Bottom Navigation | Switches active screen to **Counter** (`StitchDestination.COUNTER`) | Verified Real (`currentDestination = COUNTER`) |
| `nav_tools` | Bottom Navigation | Switches active screen to **Tools** (`StitchDestination.TOOLS`) | Verified Real (`currentDestination = TOOLS`) |
| `nav_stash` | Bottom Navigation | Switches active screen to **Stash** (`StitchDestination.STASH`) | Verified Real (`currentDestination = STASH`) |
| `nav_settings` | Bottom Navigation | Switches active screen to **Settings** (`StitchDestination.SETTINGS`) | Verified Real (`currentDestination = SETTINGS`) |

---

## 2. Counter Screen (`CounterScreen.kt`, `CounterDialogs.kt`, `StitchTapRingCanvas.kt`)

| Control / `testTag` | Screen / Dialog | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `btn_new_project` | Counter Header | Opens `NewProjectDialog` | Verified Real |
| `chip_project_<id>` | Counter Header | Switches active project in DataStore, clears undo stack & banner, refreshes Glance widget | Verified Real (`CounterViewModel.selectProject`) |
| `btn_dismiss_tip` | Onboarding Tip | Dismisses onboarding tip and persists `onboardingTipDismissed = true` | Verified Real (`CounterUiFlag.DISMISS_TIP`) |
| `chip_keep_awake` | Project Meta Strip | Toggles `keepScreenAwake` preference and updates `FLAG_KEEP_SCREEN_ON` on `MainActivity` | Verified Real (`CounterUiFlag.TOGGLE_KEEP_AWAKE`) |
| `btn_delete_project` | Project Meta Strip | Opens `DeleteProjectConfirmDialog` | Verified Real |
| `btn_confirm_delete_project` | Delete Project Dialog | Deletes active project from Room, updates active project, shows snackbar, refreshes widget | Verified Real (`CounterUiFlag.DELETE_ACTIVE_PROJECT`) |
| `btn_dismiss_milestone_banner` | Milestone Alert Banner | Dismisses active triggered milestone alert banner (Pro) | Verified Real (`CounterUiFlag.DISMISS_BANNER`) |
| `tap_ring_canvas` | Stitch-Tap Ring | Increments primary row (+1), advances all linked counters, triggers wrap toast & milestone banners, updates widget | Verified Real (`CounterViewModel.stepPrimaryRow(1)`) |
| `btn_decrement_row` | Stitch-Tap Ring | Decrements primary row (-1, clamped >= 0), rewinds linked counters, updates widget | Verified Real (`CounterViewModel.stepPrimaryRow(-1)`) |
| `btn_undo_row` | Stitch-Tap Ring | Restores previous row & linked counters snapshot (up to 25 steps) | Verified Real (`CounterViewModel.undoLastRowStep`) |
| `btn_add_linked_counter` | Linked Repeats Header | Opens `AddLinkedCounterDialog` | Verified Real |
| `btn_linked_dec_<id>` | Linked Counter Card | Decrements linked counter value (rewinds repeat if needed) and saves to Room | Verified Real (`LinkedCounterAction.DECREMENT`) |
| `btn_linked_inc_<id>` | Linked Counter Card | Increments linked counter value (wraps & increments repeats) and saves to Room | Verified Real (`LinkedCounterAction.INCREMENT`) |
| `btn_linked_reset_<id>` | Linked Counter Card | Resets linked counter value & completed repeats to 0 | Verified Real (`LinkedCounterAction.RESET`) |
| `btn_linked_link_<id>` | Linked Counter Card | Toggles `isLinkedToPrimary` (Auto-linked vs Manual) and persists to Room | Verified Real (`LinkedCounterAction.TOGGLE_LINK`) |
| `btn_linked_del_<id>` | Linked Counter Card | Deletes linked counter from Room and refreshes widget | Verified Real (`LinkedCounterAction.DELETE`) |
| `btn_unlock_pro_preview` | Milestones Gate (Free) | Opens `SubscriptionScreen` to preview/unlock Pro features | Verified Real (`onOpenSubscription`) |
| `btn_add_milestone` | Milestones Header (Pro) | Opens `AddMilestoneDialog` | Verified Real |
| `btn_milestone_toggle_<id>` | Milestone Note Row (Pro) | Toggles `isCompleted` state in Room | Verified Real (`CounterViewModel.updateMilestone`) |
| `btn_milestone_del_<id>` | Milestone Note Row (Pro) | Deletes milestone note from Room | Verified Real (`CounterViewModel.updateMilestone(..., true)`) |
| `btn_empty_create_project` | Empty Project State | Opens `NewProjectDialog` when all projects are deleted | Verified Real |
| `input_project_title`, `chip_new_craft_*`, `btn_confirm_new_project`, `btn_cancel_new_project` | `NewProjectDialog` | Validates title, creates new `CounterProject` in Room, switches to it, shows snackbar | Verified Real (`CounterViewModel.createProject`) |
| `input_counter_name`, `input_counter_repeat`, `switch_auto_advance`, `btn_confirm_linked_counter`, `btn_cancel_linked_counter` | `AddLinkedCounterDialog` | Validates name & repeat length, inserts `LinkedCounter` in Room | Verified Real (`CounterViewModel.addLinkedCounter`) |
| `input_milestone_row`, `input_milestone_title`, `input_milestone_instruction`, `btn_confirm_milestone`, `btn_cancel_milestone` | `AddMilestoneDialog` (Pro) | Validates row & title, saves `RowMilestoneNote` in Room, shows snackbar | Verified Real (`CounterViewModel.addMilestone`) |

---

## 3. Atelier Calculators (`ToolsScreen.kt`, `YarnSubAndAiSection.kt`)

| Control / `testTag` | Tab / Section | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `tools_tab_0`, `tools_tab_1`, `tools_tab_2` | Segmented Tabs | Switches between **Spacing**, **Gauge & Sizes**, and **AI & Sub** tabs | Verified Real |
| `chip_spacing_craft_knitting`, `chip_spacing_craft_crochet` | Spacing Tab | Switches shaping formula verbs between Knitting (`K`, `M1L`, `K2tog`) and Crochet (`sc`, `inc`, `sc2tog`) | Verified Real |
| `chip_mode_increase`, `chip_mode_decrease` | Spacing Tab | Switches calculation mode between Even Increase and Even Decrease | Verified Real |
| `input_spacing_stitches`, `input_spacing_change` | Spacing Tab | Live-computes Bresenham spacing formula, stitch delta, visual bead strip, and localized validation errors | Verified Real (`StitchSpacingCalculator` + localized UI) |
| `input_gauge_swatch_sts`, `input_gauge_swatch_rows`, `input_gauge_target_w`, `input_gauge_target_l`, `input_gauge_swatch_w`, `input_gauge_swatch_h`, `input_gauge_pattern_sts` | Gauge & Sizes Tab | Live-computes cast-on stitches, total rows, 10 cm gauge, and localized needle/hook drift advice | Verified Real (`GaugeAndNeedleCalculator` + localized advice) |
| `chip_size_craft_knitting`, `chip_size_craft_crochet` | Size Chart Section | Filters US/Metric/UK needle vs hook conversion chart | Verified Real |
| `input_size_chart_search` | Size Chart Section | Filters needle/hook chart by mm, US, UK, or localized yarn weight hint | Verified Real |
| `btn_unlock_pro_preview` | AI & Sub Gate (Free) | Opens `SubscriptionScreen` to unlock Yarn Sub & AI Helper | Verified Real |
| `chip_sub_pat_weight_*`, `chip_sub_alt_weight_*`, `input_sub_pat_skeins`, `input_sub_pat_meters`, `input_sub_alt_meters` | Yarn Sub Card (Pro) | Computes skeins to buy (incl. 10% buffer), compatibility rating, and localized drape guidance | Verified Real (`YarnSubstitutionCalculator` + localized guidance) |
| `input_ai_question`, `btn_ai_shaping`, `btn_ai_yarn_sub` | AI Helper Card (Pro) | Generates localized step-by-step shaping translation or yarn-sub advice (Gemini on Play when provisioned / Offline Smart Heuristic Engine fallback) | Verified Real (Fixed hardcoded English in `OfflinePatternAiHeuristic`) |

---

## 4. Yarn Stash (`YarnStashScreen.kt`)

| Control / `testTag` | Section / Dialog | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `btn_unlock_pro_preview` | Stash Gate (Free) | Opens `SubscriptionScreen` | Verified Real |
| `btn_add_yarn_skein` | Stash Header (Pro) | Opens `AddYarnSkeinDialog` | Verified Real |
| `btn_export_pdf_card` | Stash Summary Card (Pro) | Generates printable A4 PDF Project Card in app cache, opens Android Share Sheet, shows status snackbar | Verified Real (`ProjectCardExporter`) |
| `chip_stash_weight_all`, `chip_stash_weight_<weight>` | Weight Filter Strip (Pro) | Filters displayed yarn skeins and recalculates total skeins & meters/yards | Verified Real |
| `btn_skein_dec_<id>` | Yarn Skein Card (Pro) | Deducts 0.5 skein (clamped >= 0) in Room & updates total distance | Verified Real |
| `btn_skein_inc_<id>` | Yarn Skein Card (Pro) | Adds 0.5 skein in Room & updates total distance | Verified Real |
| `btn_skein_del_<id>` | Yarn Skein Card (Pro) | Opens `DeleteSkeinConfirmDialog` | Verified Real |
| `btn_confirm_delete_skein`, `btn_cancel_delete_skein` | Delete Skein Dialog | Deletes skein from Room and shows snackbar | Verified Real |
| `input_yarn_brand`, `input_yarn_colorway`, dye lot, weight chips, skeins, meters, fiber, `btn_confirm_add_yarn` | `AddYarnSkeinDialog` | Inserts new `YarnSkein` into Room and shows snackbar | Verified Real |

---

## 5. Atelier Settings (`SettingsScreen.kt`, `SettingsAccountCards.kt`, `LegalAndAboutSheets.kt`)

| Control / `testTag` | Card / Dialog | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `btn_open_auth` | Account Card (Play Signed-Out) | Opens `AuthScreen` modal | Verified Real |
| `btn_sync_now`, `btn_restore_cloud`, `btn_logout`, `btn_delete_account` | Account Card (Play Signed-In) | Syncs/restores cloud JSON backup, confirms sign out, or runs 2-step + re-auth account deletion | Verified Real |
| `btn_account_delete_web` | Account Card (Play) | Opens StudioHub online account deletion webpage | Verified Real |
| `btn_open_subscription` | Plan Summary Card | Opens `SubscriptionScreen` modal | Verified Real |
| `switch_keep_awake` | Crafting Controls Card | Persists `keepScreenAwake` in DataStore & updates window flag | Verified Real |
| `switch_volume_keys` | Crafting Controls Card | Persists `volumeKeyCounting` & enables hardware Volume Up/Down row counting | Verified Real |
| `switch_haptics` | Crafting Controls Card | Persists `hapticsEnabled` | Verified Real |
| `chip_unit_metric_cm`, `chip_unit_imperial_in` | Crafting Controls Card | Persists measurement unit (`cm/m` vs `in/yd`) across Tools & Stash | Verified Real |
| `chip_theme_system`, `chip_theme_light`, `chip_theme_dark` | Appearance Card | Persists theme preference & updates status/nav bar appearance | Verified Real |
| `switch_dynamic_color` | Appearance Card | Persists Material You dynamic color preference | Verified Real |
| `card_language_picker` | Language Card | Opens `LanguagePickerDialog` | Verified Real |
| `lang_option_system`, `lang_option_<tag>`, `btn_cancel_language` | `LanguagePickerDialog` | Updates per-app locale via `LocaleManager` (API 33+) / `AppLocaleManager` prefs | Verified Real |
| `btn_export_json` | Data & Privacy Card | Exports full JSON backup to cache, launches share sheet, shows snackbar | Verified Real |
| `btn_import_json` | Data & Privacy Card | Launches `OpenDocument` picker and restores backup JSON into Room | Verified Real |
| `btn_export_pdf_settings` | Data & Privacy Card | Exports printable Project Card PDF (enabled when Pro), shows snackbar | Verified Real |
| `btn_clear_cache` -> `btn_confirm_clear_cache` | Data & Privacy Card | Opens confirmation dialog, deletes cached export files, shows snackbar | Verified Real |
| `btn_privacy_policy`, `btn_terms_of_service`, `btn_open_licenses` | Data & Privacy / About | Opens `LegalDocumentDialog` (`btn_legal_privacy_web`, `btn_close_legal_dialog`) | Verified Real |
| `btn_settings_privacy_web` | Data & Privacy Card | Opens StudioHub online privacy policy URL | Verified Real |
| `btn_rate_app`, `btn_share_app`, `btn_send_feedback` | About StitchTally Card | Launches GitHub/Play Store review URL, Android share chooser, or GitHub Issues URL | Verified Real |
| `section_developer_preview` -> `pro_preview_switch` | Developer & Tier Preview | Expands/collapses section and toggles Free <-> Pro Preview tier | Verified Real |

---

## 6. Subscription & Auth Modal Screens (`SubscriptionScreen.kt`, `AuthScreen.kt`)

| Control / `testTag` | Modal Screen | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| `btn_subscription_back` | `SubscriptionScreen` | Closes subscription modal | Verified Real |
| `plan_option_monthly`, `plan_option_yearly`, `plan_option_lifetime` | `SubscriptionScreen` (Play) | Selects active billing plan option | Verified Real |
| `btn_subscription_upgrade` | `SubscriptionScreen` (Free) | Activates Pro Preview (`AppTier.PRO`) and shows status snackbar | Verified Real |
| `btn_subscription_downgrade` | `SubscriptionScreen` (Pro) | Switches back to Free tier (`AppTier.FREE`) | Verified Real |
| `btn_restore_purchases`, `btn_manage_subscription` | `SubscriptionScreen` (Play) | Refreshes entitlements or opens Play Store subscriptions | Verified Real |
| `btn_sub_privacy`, `btn_sub_terms` | `SubscriptionScreen` | Opens Privacy Policy / Terms of Service `LegalDocumentDialog` | Verified Real |
| `btn_auth_close`, `btn_continue_offline`, `btn_google_sign_in`, `auth_mode_sign_in`, `auth_mode_sign_up`, `btn_toggle_password_visibility`, `btn_auth_submit_email`, `btn_forgot_password` | `AuthScreen` | Closes auth modal, signs in/up via Firebase/CredentialManager (Play) or offline fallback (FOSS), sends password reset | Verified Real |

---

## 7. Native Android Superpowers

| Feature | Implementation | Expected Real Function | Code Status |
| :--- | :--- | :--- | :--- |
| **Glance Home Widget** | `StitchTallyWidget.kt` | Displays active project, row count, linked repeat; `+1 Row` & `-1 Row` buttons mutate Room DB & refresh widget | Verified Real |
| **App Shortcuts** | `src/main/res/xml/shortcuts.xml` + `src/play/res/xml/shortcuts.xml` | Deep-links into Counter, Tools, or Yarn Stash tab via `MainActivity` | Verified Real |
| **Volume-Key Counting** | `MainActivity.onKeyDown` | Increments/decrements active project row on Volume Up/Down when enabled on Counter tab | Verified Real |
| **FileProvider Share Export** | `ProjectCardExporter.kt` + `file_paths.xml` | Generates JSON backup & A4 PDF Project Card with zero storage permissions | Verified Real |
