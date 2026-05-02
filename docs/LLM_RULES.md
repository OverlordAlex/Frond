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

## Data & Consistency Rules
- Watering/fertilization events are per-plant data, tracked in their own table — NOT in the audit log
- Audit log is for macro/lifecycle events only (plant created, updated, archived, measurement added)
- Toxicity is an enum stored as its name in the DB; display via string resources for translation support
- Deleting a watering/fertilization event must recalculate the plant's lastWateredAt/lastFertilizedAt from remaining events (query latest, or null if none remain)
- When pot dimensions change during edit, auto-update lastRepottedAt to current time
- Photos are copied to internal storage to decouple from gallery; photo URIs in DB reference internal paths
- Wikidata lookup uses scientific name as the query key (not common name) for accurate results
