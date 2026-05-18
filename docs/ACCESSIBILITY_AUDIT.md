# Accessibility Audit — Frond v1

Last reviewed: 2026-05-14

Manual audit of the Compose UI codebase for common accessibility issues. Android does not ship a built-in Compose accessibility linter, so this is based on a manual code review against WCAG 2.1 AA and Material Design accessibility guidelines.

---

## Touch Targets (48dp minimum)

| Severity | File | Location | Issue |
|----------|------|----------|-------|
| High | `PlantListScreen.kt` | Room header measurement button | `Box(Modifier.size(32.dp).clickable)` — 32dp, well below 48dp minimum |
| High | `PlantDetailScreen.kt` | Remove photo IconButton | `Modifier.size(20.dp)` — 20dp, extremely small for a destructive action (lines ~386, ~399) |
| High | `PlantDetailScreen.kt` | CompassRosePicker direction buttons | 28-30dp circles with `.clickable` — each individual toggle is under 48dp |
| Medium | `PlantListScreen.kt` | Water/fertilize button | `size(44.dp)` with custom `pointerInput` — 4dp short of minimum |
| Medium | `PlantListScreen.kt` | Per-plant occupant rows in pot group | `Row` with `clickable` and only `vertical = 6.dp` padding — may be under 48dp total height |
| Medium | `MeasurementScreen.kt` | ActionToggle circle | `Modifier.size(44.dp)` — 4dp short of minimum |
| Medium | `InsightsScreen.kt` | BreakdownBarRow / expandable card rows | Clickable columns with single `labelSmall` line + 8dp bar — often under 48dp height |

**Recommendation:** Apply `Modifier.minimumInteractiveComponentSize()` to small clickable elements, or increase explicit sizes to 48dp. The 20dp remove-photo button is the most critical.

---

## Small Text (below 12sp)

| Severity | File | Location | Font Size | Notes |
|----------|------|----------|-----------|-------|
| Medium | `PlantDetailScreen.kt` | CompassRosePicker intercardinal labels | 9sp | Direction names on interactive toggles |
| Medium | `PlantDetailScreen.kt` | SunlightProfileEditor hour labels | 10sp | Time axis labels (just fixed from 8sp) |
| Medium | `LargeWateringWidget.kt` | "thirsty" / "to next" badge text | 9sp | Widget state text |
| Medium | `LargeWateringWidget.kt` | Origin, care summary text | 9sp | Informational content on widget |
| Low | `LargeWateringWidget.kt` | Scientific name | 10sp | Secondary to 12sp common name |

**Note:** Material3 `labelSmall` (11sp) is not flagged — it is within acceptable range for secondary labels.

**Recommendation:** Increase compass heatmap labels to at least 10sp. Widget text is constrained by space but should aim for 10sp minimum where possible.

---

## Missing Semantics on Custom Gestures

| Severity | File | Location | Issue |
|----------|------|----------|-------|
| High | `PlantListScreen.kt` | Water/fertilize `pointerInput` | Tap vs long-press gesture (water vs fertilize) has no `Modifier.semantics` or custom actions for TalkBack. Screen reader users cannot discover the long-press action. |
| High | `PlantDetailScreen.kt` | SunlightProfileEditor drag-to-paint | `pointerInput` on the hour block row provides no semantic description of the affordance, time range, or current pattern for screen readers. |
| Medium | `MeasurementScreen.kt` | ActionToggle checked/unchecked | Icon-based toggle with `contentDescription = null` — screen readers get the text label but not the checked state. |

**Recommendation:** Add `Modifier.semantics { customActions = ... }` for the water/fertilize gesture to expose both actions. For the sunlight editor, add a `contentDescription` summarizing the current profile state.

---

## Content Descriptions

Most interactive icons in the app are paired with visible text labels (buttons, menu items), so the icon's `contentDescription = null` is acceptable per Material guidelines. No high-severity missing descriptions were found.

Notable low-severity cases (icon is decorative alongside text):
- Leading icons in OutlinedButtons ("Fetch care data", "Search images online", etc.)
- Trophy icon in MilestonesTile (chevron has description)

These are all acceptable as-is since the associated text carries the meaning.

---

## Summary

| Category | High | Medium | Low |
|----------|------|--------|-----|
| Touch targets | 3 | 4 | 0 |
| Small text | 1 | 5 | 1 |
| Missing semantics | 2 | 1 | 0 |
| Content descriptions | 0 | 0 | 6 |

**Status:** All issues from initial audit remain open as of 2026-05-14. Additionally, 20dp icons appear in `SettingsScreen.kt` (fertilizer delete) and `AchievementsScreen.kt` (milestone icons at 44dp — close to threshold). The `InsightsScreen.kt` and `InsightsCharts.kt` files were not part of the original audit but contain dense clickable content (expandable cards, sparklines, compass) that should be reviewed.

**Priority fixes:**
1. Remove-photo IconButton: increase from 20dp to 48dp (or use `minimumInteractiveComponentSize`)
2. Room measurement button: increase from 32dp to 48dp
3. Add semantic custom actions for water/fertilize long-press gesture
4. Increase compass heatmap intercardinal labels from 8sp to 10sp
5. Review Insights expandable cards for touch target compliance (dense layouts with small hit areas)
