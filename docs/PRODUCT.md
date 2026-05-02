# PlantTracker - Product Direction

## Overview
Personal plant tracking application for managing houseplants. Single-user, not designed for scale.

## Core Features

### Plant List (Home Screen)
- Vertical scrolling card list of all active plants
- Each card: photo grid, scientific name, common name, days since watered
- Water button (tap = water, long-press = fertilize) with haptic feedback and 10-min cooldown
- Add plant FAB
- Archived plants shown below a divider in greyscale, with archived date instead of watered date

### Plant Detail Screen
- **Read-only mode**: Plant info at top, timeline at bottom, edit + measurements + remove buttons
- **Edit/Add mode**: Form with all plant fields, save/cancel; required fields validated before save
- **Archived mode**: Always read-only, shows removal details, undelete button in top bar
- Timeline: measurements are clickable to reveal delete button

### Measurement Entry Screen
- Quick entry form with date/time (defaults to now)
- Optional fields: soil moisture (%), light (lux), pH, height (cm), air temp (°C), soil temp (°C), notes

## Data Model
- **Plants**: details + watering/fertilization timestamps, archival with reason/cause, pot diameter/depth/outer description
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
