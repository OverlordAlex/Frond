# PlantTracker - LLM Rules & Directions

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

## Domain Rules
- Watering/fertilization events are per-plant data, tracked in their own table — NOT in the audit log
- Audit log is for macro/lifecycle events only (plant created, updated, archived, measurement added)
- Plant archival must capture a reason (given away, died, etc.) and an optional cause (suspected cause of death)
- Archived plants remain in the list (greyscale, below a divider) — not hidden
- Required fields (scientificName, commonName) must be validated before saving — highlight errors, don't silently fail
- Toxicity is an enum stored as its name in the DB; display via string resources for translation support
- When adding a new location, auto-select it in the dropdown
- Water button has a 10-minute cooldown with haptic feedback and icon change
- Fertilize via long-press with fill animation; same 10-minute cooldown as watering
- Measurements require at least one value — don't allow saving empty entries
- All timeline entries (measurements AND watering/fertilization) should be deletable
- Provide quick photo add from read-only detail screen without entering edit mode
- Deleting a watering/fertilization event must recalculate the plant's lastWateredAt/lastFertilizedAt from remaining events
- When pot dimensions change during edit, auto-update lastRepottedAt to current time
