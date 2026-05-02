# PlantTracker - Product Direction

## Overview
Personal plant tracking application for managing houseplants. Single-user, not designed for scale.

## Core Features

### Plant List (Home Screen)
- Vertical scrolling card list of all active plants
- Each card: photo grid, scientific name, common name, days since watered
- Water button (tap = water, long-press = fertilize)
- Add plant FAB

### Plant Detail Screen
- **Read-only mode**: Plant info at top, timeline at bottom, edit + measurements buttons
- **Edit/Add mode**: Form with all plant fields, save/cancel

### Measurement Entry Screen
- Quick entry form with date/time (defaults to now)
- Optional fields: soil moisture (%), light (lux), pH, height (cm), air temp (°C), soil temp (°C), notes

## Data Model
- **Plants**: details + watering/fertilization timestamps, archival with reason/cause
- **PlantPhotos**: multiple per plant, stored as internal file paths
- **WateringEvents**: per-plant history of every watering and fertilization
- **Measurements**: timestamped logs (doubles as notes when only notes filled)
- **Locations**: house locations for dropdown
- **AuditLog**: macro events only (plant created/updated/archived, measurements added)

## Design Decisions
- Photos copied to internal storage (persist beyond gallery changes)
- Notes and measurements share a table
- Watering/fertilization tracked per-plant in dedicated table (not audit log)
- Audit log reserved for macro events (plant lifecycle, not individual waterings)
- Archival captures reason (given away, died) and optional cause (suspected cause of death)
- Archived plants hidden from main list but not deleted
- No authentication needed
