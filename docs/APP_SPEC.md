# StitchTally (`io.appfactory.stitchtally`) — Product & Engineering Spec

- **Slug**: `stitch-tally`
- **Cluster**: Fiber Arts, Knitting & Crochet Utility
- **Tagline**: Ad-free offline knitting & crochet multi-row counter, linked repeat tracker, gauge calculator & yarn stash.
- **Primary ASO Keyword**: `knitting crochet row counter offline no ads`
- **Secondary ASO Keywords**: `row counter app no subscription android`, `yarn stash tracker offline`, `knitting gauge swatch calculator`, `crochet stitch repeat counter`

## Design Archetype & Visual Identity
Merino Wool Atelier & Linen Pattern Book — warm unbleached wool (#FBF7F2) / indigo-dyed loom (#161522) surfaces, madder-rose yarn (#BE185D) & eucalyptus-sage (#047857), Lora editorial serif headings paired with Nunito rounded UI and tabular stitch numerals, and an interactive Canvas Giant Tactile Stitch-Tap Ring with bead-progress arc and soft haptic clicks.

## Native Android Superpower
Glance Widget ('Active Project Row Counter with +1 / -1 Controls') + Optional Volume-Key Hands-Free Increment + App Shortcuts ('Resume Project', 'Gauge Calc', 'Yarn Stash').

## Core Hardware / Algorithmic Engine
Pure-Kotlin Multi-Counter Link Engine (parent row counter automatically advances linked cable/shaping/colorwork repeat counters with modulo reset & milestone alerts), Knitting/Crochet Gauge Swatch & Even Increase/Decrease Spacing Calculator (Bresenham-style balanced stitch distribution), Yarn Yardage/Weight substitution calculator, Room DB (exportSchema = true).

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Unlimited offline knitting & crochet projects with primary row counter + linked repeat/shaping secondary counters (zero subscriptions)
- Giant Tactile Canvas Tap-Ring with subtle haptic feedback, undo button, and screen-awake toggle while crafting
- Even Increase & Decrease Stitch Spacing Calculator (computes exact balanced repeat instructions like 'K4, K2tog x6')
- Gauge Swatch & Hook/Needle US-Metric-UK Size Conversion Reference Chart
- Glance Home Screen Widget to tap rows without even opening the app

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Interactive Row-by-Row Pattern Notes & Chart Progress Highlighter with milestone alerts ('Change to Color B on Row 24')
- Offline Yarn Stash Inventory (track dye lots, fiber weight, skeins, yardage/meters remaining & project allocation)
- Yarn Substitution & Total Project Yardage Estimator (compare gauge & meters-per-100g across yarn weights)
- Printable Project Card & Pattern Progress Summary PDF/JSON Backup Export
- AI Pattern & Yarn-Sub Helper (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): translates shaping/increase math into plain row instructions and advises on yarn-weight substitutions.

## PRO Tier AI Feature (Firebase AI Logic / Gemini in `src/play/`, Offline Heuristic in `src/foss/`)
AI Pattern & Yarn-Sub Helper (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): translates shaping/increase math into plain row instructions and advises on yarn-weight substitutions.

## Required Maestro E2E Flows
- `.maestro/launch-and-count-rows.yaml`
- `.maestro/linked-repeats-and-spacing-calc.yaml`
- `.maestro/pro-preview-and-yarn-stash.yaml`
