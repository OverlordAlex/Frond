# Frond - LLM Rules & Directions

## Process Rules
1. **Everything documented**: Product in `docs/PRODUCT.md`, standards in `docs/CODING_STANDARDS.md`, LLM rules here.
2. **Extract feedback into rules**: Condense user feedback into rules here. Check rules before and after code generation.
3. **Ask on ambiguity**: If stuck in a loop or facing ambiguity, stop and ask.
4. **Commit after each iteration**: Ensure compilation, meaningful commit message, CHANGELOG entry with LLM-reproducible instructions.
5. **Be concise**: Minimal output.
6. **Modern Android**: Compose, Room, native/well-known libraries.

## Code Rules
- Check all rules before generating code
- Verify compliance after; iterate if violated
- No unnecessary comments
- Functional first, aesthetic second
- Audit all data mutations through repository

## Data & Consistency Rules
- Species data (scientific name, common name, toxicity, local names, `careAliasName`) is shared via the `Species` table — multiple plants reference the same species. Pet-toxicity enrichment columns (`petToxicAnimals`, `toxicitySeverity`, `toxicitySymptoms`) are optional text on `Species`; keep them consistent with bundled catalog / `CareDataService` merges when enriching from `CatalogEntry`.
- Plant-specific data (location, soil, pot, watering, archival, optional **`placement`** tag for lighting UX) stays on the `Plant` table
- Per-occupant data (height, flowering events, notes) goes on `OccupantEvent` via `PlantOccupant` — NOT on measurements or watering events
- Watering/fertilization events are per-plant data, tracked in `WateringEvent` — NOT in the audit log. Fertilization events can optionally reference a `Fertilizer` product via `fertilizerId`.
- Audit log is for macro/lifecycle events only (plant created, updated, archived, measurement added)
- Toxicity is a Kotlin enum (`Toxicity`) stored as its name string in the DB; display via string resources for translation support
- Deleting a watering/fertilization event must recalculate the plant's lastWateredAt/lastFertilizedAt from remaining events
- When pot dimensions change during edit, auto-update lastRepottedAt to current time
- Photos are copied to internal storage; photo URIs in DB reference internal paths; photos can optionally be assigned to an occupant via `occupantId`
- Wikidata lookup uses scientific name as query key; fetches ALL language labels and stores as Map on Species
- Species are seeded from bundled `assets/houseplants.json` on first launch (when table is empty)
- `findOrCreateSpecies` deduplicates by scientific name and merges local names
- Height column was removed from `Measurement` in migration 5→6 — height is per-occupant via `OccupantEvent.TYPE_HEIGHT`
- Location has `room` + `spot` (optional) + per-room `windowDirection` and `sunExposure`; display format "Room · Spot"
- Database is at version **11** with explicit incremental migrations (through `MIGRATION_10_11`); never use destructive fallback
