# PlantTracker - Product Direction

## Overview
Personal plant tracking application for managing houseplants. Single-user, not designed for scale.

## Core Features

### Plant List (Home Screen)
- Vertical scrolling card list of all active plants
- Each card: photo grid, scientific name, common name, days since watered, last fertilized
- Water button (tap = water, long-press = fertilize)
  - Haptic feedback on action
  - 10-minute cooldown to prevent accidental repeats; icon changes during cooldown
  - Fertilize: visual fill-up animation on long-press
- Add plant button in top bar
- Archived plants shown below a "Former Plants" divider in greyscale, with archived date

### Plant Detail Screen
- **Read-only mode**: Plant info at top (species data from shared table), timeline at bottom, edit + measurements buttons
  - Quick "Add Photo" button (no need to enter edit mode)
  - Local names shown with German highlighted; expandable to show all languages
- **Edit/Add mode**: Form with species and plant-specific fields
  - Common name field with autocomplete from existing species database
  - Wikipedia search button next to common name (to look up scientific name)
  - Scientific name field with Wikidata lookup button (fetches multi-language local names)
  - Verify on Wikipedia link for scientific name
  - Required fields (scientific name, common name) validated before save
  - Location auto-selects newly created entries
- **Archived mode**: Always read-only, shows removal details, undelete button in top bar
- Timeline: all entries (measurements, watering, fertilization) are clickable to reveal delete

### Measurement Entry Screen
- Quick entry form with date/time (defaults to now)
- Optional fields: soil moisture (%), light (lux), pH, height (cm), air temp (°C), soil temp (°C), notes
- At least one value required before saving

## Data Model
- **Species**: shared scientific data — scientific name, common name, toxicity, local names (multi-language map). Referenced by plants.
- **Plants**: per-pot data — speciesId FK, location, soil type, pot details, notes, watering times, archival. Multiple plants can reference the same species.
- **PlantPhotos**: multiple per plant, stored as internal file paths
- **WateringEvents**: per-plant history of every watering and fertilization
- **Measurements**: timestamped logs (doubles as notes when only notes filled)
- **Locations**: house locations for dropdown
- **AuditLog**: macro events only (plant created/updated/archived/unarchived, measurements added)

## Design Decisions
- Species data is shared: editing species fields on one plant updates all plants of that species
- Photos copied to internal storage (persist beyond gallery changes)
- Notes and measurements share a table
- Watering/fertilization tracked per-plant in dedicated table (not audit log)
- Audit log reserved for macro events (plant lifecycle, not individual waterings)
- Archival captures reason (given away, died, other) and optional cause (suspected cause of death)
- Archived plants shown in greyscale at bottom of list, not hidden
- Toxicity stored as enum name in DB, displayed via string resources for translation readiness
- Pot details: diameter (primary), depth, and outer pot description
- Pastel green theme with light background, no dynamic colors
- No authentication needed

## AI / Smart Features
- **Local name lookup**: Wikidata API query using scientific name to retrieve common names in all available languages. Results cached on the species record.
- **Scientific name lookup**: Browser-based Wikipedia search from common name; verification link for entered scientific name.
- **Species autocomplete**: Bundled database of ~50 common houseplants with scientific names and toxicity for instant offline autocomplete.

## Future Features
- **Image-based plant diagnosis**: On-device image analysis for disease/pest detection (e.g. TensorFlow Lite / MediaPipe custom model). Noted for later implementation.
