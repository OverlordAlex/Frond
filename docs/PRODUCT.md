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
- Add plant FAB
- Archived plants shown below a "Former Plants" divider in greyscale, with archived date

### Plant Detail Screen
- **Read-only mode**: Plant info at top, timeline at bottom, edit + measurements buttons
  - Quick "Add Photo" button (no need to enter edit mode)
- **Edit/Add mode**: Form with all plant fields, save/cancel
  - Required fields (scientific name, common name) validated before save — errors highlighted
  - Scientific name lookup: opens Wikipedia search in browser; verify link when name is entered
  - Local name lookup: Wikidata API button (uses scientific name to fetch German common name)
  - Location auto-selects newly created entries
- **Archived mode**: Always read-only, shows removal details, undelete button in top bar
- Timeline: all entries (measurements, watering, fertilization) are clickable to reveal delete

### Measurement Entry Screen
- Quick entry form with date/time (defaults to now)
- Optional fields: soil moisture (%), light (lux), pH, height (cm), air temp (°C), soil temp (°C), notes
- At least one value required before saving

## Data Model
- **Plants**: details + watering/fertilization timestamps, archival with reason/cause, pot diameter/depth/outer description, lastRepottedAt (auto-updates when pot dimensions change)
- **PlantPhotos**: multiple per plant, stored as internal file paths
- **WateringEvents**: per-plant history of every watering and fertilization
- **Measurements**: timestamped logs (doubles as notes when only notes filled)
- **Locations**: house locations for dropdown
- **AuditLog**: macro events only (plant created/updated/archived/unarchived, measurements added)

## Design Decisions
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
- **Local name lookup**: Wikidata API query using scientific name to retrieve the German common name. Requires network.
- **Scientific name lookup**: Browser-based Wikipedia search from common name; verification link for entered scientific name.

## Future Features
- **Image-based plant diagnosis**: On-device image analysis for disease/pest detection (e.g. TensorFlow Lite / MediaPipe custom model). Noted for later implementation.
