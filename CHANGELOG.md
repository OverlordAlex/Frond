# Changelog

## [0.2.0] - 2026-05-02

### Watering history & plant archival
**LLM Instructions**: Create a dedicated `watering_events` table to track per-plant watering and fertilization history (type: WATERED/FERTILIZED, timestamp). Remove WATERED/FERTILIZED entries from audit log — audit log should only contain macro events (plant created, updated, archived, measurement added). Replace `isArchived: Boolean` on Plant with `archivedAt: Long?`, `archiveReason: String?` (given away, died, etc.), and `archiveCause: String?` (suspected cause). Add `archivePlant` DAO query and repository method. Update plant detail timeline to source watering events from the new table instead of audit log. Bump DB version with destructive migration.

## [0.1.0] - 2026-05-02

### Initial Setup
**LLM Instructions**: Set up a Jetpack Compose Android app for personal plant tracking. Create Room database with tables for plants (photos, names, location, soil type, toxicity, pot size, notes, watering/fertilization timestamps), measurements (soil moisture, light, pH, height, temperatures, notes), locations, and audit log. Build three screens: (1) plant list with photo cards, water/fertilize buttons, and add FAB; (2) plant detail with read-only/edit/add modes plus timeline; (3) measurement entry for quick data capture. Use Navigation Compose with type-safe routes, MVVM, Coil for images, Material3 theming with plant-themed colors.
