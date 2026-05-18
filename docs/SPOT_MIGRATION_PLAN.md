# Spot → Placement Migration Plan

## Overview

Remove `Location.spot` (currently a free-text sub-location within a room) and consolidate with `Plant.placement` (a structured enum-like field). The "spot" concept is redundant with placement — both describe where within a room a plant sits.

## Current State

### Location.spot
- **Entity**: `Location.spot: String?` (nullable, free-text)
- **Set in**: `LocationDialog` / `AddLocationDialog` / `EditLocationDialog` in `PlantDetailScreen.kt`
- **Used for**:
  - `Location.displayName`: shows "Room · Spot" when spot is set
  - `PlantUiState.spot`: carried into list view model for grouping/sorting
  - `RoomGroup.spots`: distinct spots per room, shown in room measurement dialog
  - `InsightsViewModel`: grouped by room/spot for analytics
  - `PlantListScreen`: spot labels within rooms

### Plant.placement
- **Entity**: `Plant.placement: String?` (nullable, constrained values)
- **Current values**: `"floor"`, `"windowsill"`, `"shelf"`, `"hanging"`, `"desk"`, or `null`
- **Desired values**: `"floor"`, `"bookcase"`, `"windowsill"`, `"shelf"`, `"other"`, or `null`
- **Set in**: Placement dropdown on `PlantDetailScreen` (edit form)
- **Used for**: `GrowLightAdvisor` (distance/PPFD estimates), `LightAnalysisCard`, list sorting

## Migration Strategy

### Phase 1: Update Placement Values
1. Add `"bookcase"` and `"other"` to placement options
2. Remove `"hanging"` and `"desk"` (or map: `"desk"` → `"other"`, `"hanging"` → `"other"`)
3. Update `GrowLightAdvisor.PLACEMENT_DISTANCES` with new entries
4. DB migration to remap existing values

### Phase 2: Migrate Spot Data
1. For each Location with a non-null `spot`:
   - If spot matches a placement value (case-insensitive), set `Plant.placement` for all plants at that location (only if plant doesn't already have a placement)
   - Common mappings: "windowsill" → `"windowsill"`, "bookshelf"/"bookcase" → `"bookcase"`, "floor" → `"floor"`, "shelf" → `"shelf"`
   - Everything else: log as unmapped, set placement to `"other"` or leave null
2. This is a data migration in Room — needs careful handling since it spans two tables

### Phase 3: Remove Spot
1. Drop `spot` column from `locations` table (Room migration)
2. Remove `Location.spot` from entity
3. Remove `spot` parameter from `LocationDialog`, `AddLocationDialog`, `EditLocationDialog`
4. Remove `PlantUiState.spot` field
5. Remove `RoomGroup.spots` field
6. Update `InsightsViewModel` to not group by spot
7. Update room measurement dialog to not show spot picker
8. Remove `Location.displayName` spot logic — just show room name

## Files Affected

| File | Change |
|------|--------|
| `data/entity/Location.kt` | Remove `spot` field and `displayName` logic |
| `data/PlantDatabase.kt` | Add migration to remap spots → placements, drop column |
| `data/dao/PlantDao.kt` | Remove `ORDER BY spot`, spot-related queries |
| `data/repository/PlantRepository.kt` | Remove `spot` from `addLocation` |
| `ui/plantdetail/PlantDetailScreen.kt` | Remove spot from `LocationDialog`, update placement options |
| `ui/plantlist/PlantListViewModel.kt` | Remove `PlantUiState.spot`, `RoomGroup.spots` |
| `ui/plantlist/PlantListScreen.kt` | Remove spot labels, update room measurement dialog |
| `ui/insights/InsightsViewModel.kt` | Remove spot-based grouping |
| `ui/insights/InsightsScreen.kt` | Remove spot display |
| `util/GrowLightAdvisor.kt` | Update `PLACEMENT_DISTANCES` for new values |

## Risks

- **Data loss**: Spots that don't map cleanly to placements will lose their specific label. Users who used spots creatively (e.g., "next to the TV", "bathroom shelf") lose that context.
  - **Mitigation**: Before dropping the column, log or migrate spot text into plant notes if it doesn't map to a placement.
- **Sorting stability**: List sorting currently uses `spot` as a secondary key. After migration, placement serves this role. Plants that shared a spot but have different placements may reorder.
- **Insights breakage**: Any insights that aggregate by spot will need reworking or removal.

## Open Questions

1. Should we preserve unmapped spot values anywhere (plant notes, a temporary field)?
2. Should `"hanging"` become its own placement or map to `"other"`? It's useful for grow light distance calculations.
3. Is the room measurement dialog (which currently shows spots) still needed at all, or should it just measure for the whole room?
