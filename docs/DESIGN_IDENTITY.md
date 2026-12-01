# Design Identity — StitchTally (`io.appfactory.stitchtally`)

## 1. Visual Archetype & Brand Mood
- **Archetype**: *Merino Wool Atelier & Linen Pattern Book* (Editorial Ink meets Tactile Instrument)
- **Brand Mood**: Warm, unhurried textile studio — crisp linen paper, botanical madder-rose and eucalyptus-sage natural dyes, tactile stitch markers, and whisper-quiet precision. Zero neon clutter, zero generic purple Material templates, zero ad-banner noise.
- **Core Emotional Promise**: "Put your phone beside your yarn bowl, tap without looking, and never lose your row or cable repeat again."

## 2. Color System (`ui/theme/Color.kt`)
Material You dynamic color is supported as an **optional toggle in Settings** (default `false`), so StitchTally's signature atelier identity is unmistakable on first launch.

### Light Mode — *Unbleached Merino & Madder Dye*
| Token | Hex | Role |
|---|---|---|
| `background` / `surface` | `#FBF7F2` | Unbleached wool paper canvas |
| `surfaceContainerLow` | `#F5EFE6` | Linen pattern card background |
| `surfaceContainer` | `#EFE7DC` | Secondary counter tiles & tool strips |
| `surfaceContainerHigh` | `#E7DDD0` | Pressed states & bottom sheet containers |
| `onSurface` | `#231D1A` | Deep espresso-walnut ink (`> 12:1` contrast) |
| `onSurfaceVariant` | `#5F534C` | Warm taupe secondary labels (`> 5.8:1` contrast) |
| `primary` | `#BE185D` | Madder-rose natural yarn dye (primary tap ring & CTAs) |
| `onPrimary` | `#FFFFFF` | Crisp white on madder-rose (`> 5.4:1` contrast) |
| `primaryContainer` | `#FCE2EC` | Soft rose-blush badge & active pill |
| `onPrimaryContainer` | `#5C072B` | Deep berry text on rose container |
| `secondary` | `#047857` | Eucalyptus-sage botanical dye (linked repeats & milestones) |
| `onSecondary` | `#FFFFFF` | White on eucalyptus (`> 5.4:1` contrast) |
| `secondaryContainer` | `#D1FAE5` | Soft sage wash for completed repeats |
| `onSecondaryContainer` | `#064E3B` | Deep pine ink |
| `tertiary` | `#B45309` | Marigold-ochre stitch marker accent (alerts & Pro badges) |
| `onTertiary` | `#FFFFFF` | White on ochre |
| `tertiaryContainer` | `#FEF3C7` | Warm beeswax highlight |
| `onTertiaryContainer` | `#5C2A04` | Roasted amber text |
| `outline` / `outlineVariant` | `#8C7E75` / `#DED3C5` | Fine linen hairline rules |
| `error` | `#B91C1C` | Carmine alert |

### Dark Mode — *Indigo-Dyed Loom*
| Token | Hex | Role |
|---|---|---|
| `background` / `surface` | `#161522` | Deep indigo-dyed loom canvas |
| `surfaceContainerLow` | `#1E1D2E` | Indigo card surface |
| `surfaceContainer` | `#26253A` | Secondary counter wells & nav bar |
| `surfaceContainerHigh` | `#302F47` | Elevated sheets & chips |
| `onSurface` | `#F4EDE4` | Warm cream-wool text (`> 13:1` contrast) |
| `onSurfaceVariant` | `#B8B0C2` | Muted lavender-linen secondary ink (`> 7.2:1` contrast) |
| `primary` | `#F472B6` | Luminous rose-pink yarn (`> 6.2:1` on indigo) |
| `onPrimary` | `#4A0523` | Deep plum on rose |
| `primaryContainer` | `#7A123E` | Velvet madder container |
| `onPrimaryContainer` | `#FFD9E7` | Pale blush text |
| `secondary` | `#34D399` | Luminous eucalyptus-mint (`> 8.4:1` on indigo) |
| `onSecondary` | `#023826` | Deep forest ink |
| `secondaryContainer` | `#0B4F3B` | Dark botanical sage container |
| `onSecondaryContainer` | `#B7F7DC` | Soft mint text |
| `tertiary` | `#FBBF24` | Warm brass stitch-marker gold |
| `onTertiary` | `#422006` | Deep walnut ink |
| `tertiaryContainer` | `#613408` | Burnished amber container |
| `onTertiaryContainer` | `#FDE68A` | Light honey text |
| `outline` / `outlineVariant` | `#6E6882` / `#383650` | Subtle loom-thread dividers |
| `error` | `#FCA5A5` | Soft coral alert |

## 3. Typography Pairing (`ui/theme/Type.kt`)
All fonts are bundled locally in `app/src/main/res/font/` under the SIL Open Font License (zero runtime font downloads):
- **Display & Editorial Headings**: **Lora** (`lora_regular.ttf`, `lora_semibold.ttf`, `lora_bold.ttf`) — calligraphic pattern-book serif for project titles, screen headings, and milestone banners.
- **UI Body, Controls & Numerals**: **Nunito** (`nunito_regular.ttf`, `nunito_medium.ttf`, `nunito_semibold.ttf`, `nunito_bold.ttf`) — warm, rounded humanist sans with `fontFeatureSettings = "tnum"` on all row counters, repeat fractions, gauge ratios, and yardage figures so digits never jitter while tapping.

## 4. Signature Micro-Interaction & Haptics
1. **Giant Tactile Stitch-Tap Ring (`StitchTapRingCanvas.kt`)**:
   - Custom Jetpack Compose `Canvas` dial (`236.dp` compact / adaptive) featuring a linen-stitched outer track, a madder-rose progress arc, eucalyptus-sage **knitted bead markers** positioned along the circumference (showing linked repeat modulo progress or target row milestones), and a spring-animated inner wool medallion (`animateFloatAsState` with `Spring.DampingRatioMediumBouncy`).
   - Tapping the ring increments the primary row counter, cascades all linked repeat/shaping counters, rolls the giant tabular row numeral with `AnimatedContent`, and fires a crisp haptic click (`HapticFeedbackType.TextHandleMove`; upgraded to `HapticFeedbackType.LongPress` when a repeat wraps or a pattern milestone hits).
   - Dedicated accessible `-1` and `Undo` controls sit beside the ring (`>= 48.dp` touch targets) so accidental taps are effortless to reverse.
2. **Volume-Key Hands-Free Increment**:
   - Optional setting in `MainActivity` intercepts `KEYCODE_VOLUME_UP` (+1 row) and `KEYCODE_VOLUME_DOWN` (-1 row) when enabled on the Counter tab so crafters can keep both hands on needles or hook.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`StitchTallyWidget`)**:
   - Displays active project title, live primary row count (`Row 18 / 60`), active linked repeat summary, and direct **`-1`** and **`+1`** `ActionCallback` buttons that mutate Room DB and refresh the widget immediately without opening the app.
2. **Static App Shortcuts (`res/xml/shortcuts.xml`)**:
   - **Resume Project** -> opens Counter tab
   - **Gauge & Spacing Calc** -> opens Tools tab
   - **Yarn Stash** -> opens Stash tab

## 6. Accessibility, Rotation & 150% Font-Scale Resilience
- Edge-to-edge enabled (`enableEdgeToEdge()`) with proper `Scaffold` insets and `navigationBarsPadding()` / `imePadding()`.
- Every interactive control has minimum `48.dp` touch target and explicit `contentDescription` / `Modifier.testTag(...)`.
- Navigation labels, chip labels, card headers, and button text use `maxLines = 1` or `2` with `TextOverflow.Ellipsis`, `FlowRow` / horizontal-scrollable chip strips, and `verticalScroll` / `LazyColumn` layouts so **150% system font scale** and **landscape rotation** never clip or overlap.
- Instant value on first launch: pre-seeds one authentic sample project (*Nordic Cable Cardigan*) with linked repeats and sample milestones (plus one-tap new project creation) and a lightweight dismissible first-run atelier tip banner rather than a blocking multi-page onboarding wall.
