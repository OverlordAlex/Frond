# Frond - Product Direction

## Overview
Personal plant tracking application for managing houseplants. Single-user, not designed for scale. Targets Android 16+ (minSdk 36) for access to latest platform features including on-device AI.

## Core Features

### Plant List (Home Screen)
- **Primary grouping: by room** — one `RoomContainerCard` per room, collapsible with tap on header. Room order customizable via drag-to-reorder sheet, persisted in `ApiKeyStore.getRoomOrder`.
- Within each room card: plants sorted by watering urgency (needs-water first, then by estimated next watering date)
- Each plant row has a **4dp left accent bar** — primary color when the plant needs water, neutral (`surfaceContainerLow`) otherwise. Room card border is tinted primary when any plant inside needs water.
- Inside expanded room cards: plants grouped by pot (`PotGroupSection` for multi-plant pots, `PlantRow` for singles), separated by dividers
- Each row: photo grid, scientific name, common name, days since watered, last fertilized, outdoor icon if applicable, location display
- Water button (tap = water, long-press = fertilize)
  - Haptic feedback on action
  - 10-minute cooldown to prevent accidental repeats; icon changes during cooldown
  - Button disabled when both watering and fertilizing cooldowns are active
  - Fertilize: visual fill-up animation on long-press
- Top bar: Add plant (+), Settings (gear), Species Explorer (leaf), Insights (chart)
- Room filter dropdown in top bar (rooms populated from plants; filter only appears when multiple rooms exist)
- Room measurement dialog (`RoomMeasurementDialog`): quick entry of room-level air temperature/humidity for a room (optional spot filter); **Save** applies room-level readings, **Save & Batch Measure** opens `BatchMeasurementSheet` to walk plant-by-plant through moisture/light/pH/temp/humidity/notes with a shared timestamp; measurement chip on room header shows "measured today" state
- Archived plants shown below a "Former Plants" divider in greyscale (flat list, not grouped by room), with archived date
- Title tap opens Debug Log screen when Debug Mode is enabled in Settings
- List scrolls to top when returning from adding a new plant

### Plant Detail Screen
- **Read-only mode**: Layout prioritized top-to-bottom:
  1. Photo gallery with "Quick Add Photo" button
  2. Names (common, scientific)
  3. Latest Note (if any)
  4. Latest Readings card (per-field with timestamps, out-of-range color coding, last watered/fertilized as date or "Today"; moisture, pH, humidity, temperature, height)
  5. Light Analysis card (dedicated multi-layer visualization):
     - Lux bar: species range band, raw reading marker, estimated peak dot (green/red for in/out of range)
     - DLI bar: species DLI range, typical houseplant reference band (scaled by species category), estimated DLI dot with uncertainty whiskers, warning threshold at 50% of species minimum
     - Monthly projection strip: 12-month DLI forecast (green=adequate, amber=marginal, red=insufficient) with current month highlighted and summary text for problem months
     - **Grow-light advisor** (`GrowLightAdvisor.kt`): when projection shows low-light months, expand advice for fixture/runtime suggestions using DLI gap, species light category, and the plant's **placement** style (floor, windowsill, shelf, etc.)
  6. Key info (location, soil type)
  7. Description (free text notes)
  8. Action button (Add Note)
  9. Care data section (expandable care ranges or fetch button)
  10. Local names (expandable, main language highlighted)
  11. Plant details (expandable: toxicity, pot dimensions, last repotted)
  12. **Pet toxicity** (`PetToxicityCard`): when enriched from bundled PlantSmart-linked catalog data, shows toxic animals list, severity, and symptom hints from `Species` (`petToxicAnimals`, `toxicitySeverity`, `toxicitySymptoms`)
  13. **Seasonal care schedule** (`SeasonalScheduleCard`): derived from bundled care notes, bloom/growth signals, and seasonal watering patterns — spring/summer/autumn/winter action lists
  14. Fertilizer edit dialog (`EditFertilizerDialog`) for linking fertilization events to specific products
  15. **Watering insight** (`WateringInsightCard`): Shows number of watering events, average interval in days, last watered date, and next estimated date. Expandable "How is this calculated?" section explains the weighted average algorithm.
  16. **Birthday badge**: If the plant's acquisition anniversary is today, shows a party hat icon with "{N} year(s) today!" in a tertiary container chip.
  17. Timeline (all entries: measurements, watering, fertilization, occupant events — clickable to reveal delete)
- **Full-screen photo viewer**: Tap any photo to open in full-screen with zoom/pan support
- **Edit/Add mode**: Form with species and plant-specific fields
  - Common name field with autocomplete from: (1) existing species in user's collection, (2) bundled catalog of 3300+ houseplants with thumbnails
  - Selecting a catalog entry pre-fills scientific name and triggers local data enrichment (care ranges, blooming, sunlight, watering notes, auto-generated description)
  - Top bar title shows "Add {commonName}" when adding a new plant and common name is entered
  - Wikipedia search button next to common name (to look up scientific name)
  - Scientific name field with Wikidata lookup button (fetches multi-language local names)
  - Verify on Wikipedia link for scientific name
  - Required fields (scientific name, common name) validated before save
  - Location auto-selects newly created entries; "Add Location" dialog includes room, spot, and outdoors toggle
  - Sun icon (WbSunny) shown on location dropdown, plant list card, and detail page for outdoor locations
  - Acquired date (month + year dropdowns)
  - Description field (free text)
  - Last Repotted date picker
  - **Placement** (dropdown): optional tag such as floor/stand, windowsill, shelf, hanging — saved on `Plant.placement`; feeds grow-light advisor distance/runtime heuristics
  - **Compass window direction** (`CompassReader`): When editing location, user can tap a compass icon to read the device compass. Uses accelerometer + magnetometer with a circular moving average (last 5 readings) for smooth, stable direction. Accuracy indicator warns when compass needs calibration (figure-8 motion).
- Top bar actions: Health Check (hospital icon), Edit, Delete. Health Check navigates to AI diagnosis.
- **Archived mode**: Always read-only, shows removal details, undelete button in top bar
  - "Was never in collection" archive reason hides the plant from the list entirely

### Measurement Entry Screen
- Quick entry form with date/time (defaults to now)
- Optional fields: soil moisture (1–10, dry → wet), light (0–2000, dark → bright), pH (3.5–8, acidic → alkaline), air temp (°C), soil temp (°C), humidity (0–100%), notes
- **Device light sensor** (`LightSensorReader`): Tap sensor icon on light field to start an 8-second max-lux capture. User rotates phone to find peak light. Progress bar shows elapsed time, field updates with running maximum. Value stored as `isRawLightReading = true` (bypasses calibration factor). Sensor icon changes color (primary when raw reading active).
- Height is tracked per-occupant via OccupantEvents, not on the measurement form
- Soil moisture accepts decimal values (e.g. 3.5); stored as raw value, multiplied by 10 for comparison against API 0–100% ranges
- At least one value required before saving
- **Watering deduplication**: Both measurement screen and quick-water from plant list check `hasWateringEventForDay` before creating watering/fertilization events, preventing duplicate entries on the same day.

### Health Check (Beta)
- On-device AI plant diagnosis using Gemini Nano via ML Kit Prompt API
- Two entry modes: camera photo or gallery image
- Two-pass analysis: initial summary of visible symptoms, then diagnosis with care recommendations
- Device capability check with clear messaging for unavailable/downloading states
- Beta disclaimer — photo is NOT saved to plant gallery
- Diagnosis results logged to `AiDiagnosisLog` table

### Settings Screen
- **Location**: City text field (auto-populated from device timezone on first launch via Geocoder), hemisphere display (derived from latitude), "Detect from timezone" button, **monthly temperature averages** (collapsible, starts collapsed, shows min–max °C per month with current month highlighted), primary window direction (cardinal compass, influences DLI estimates)
- **Light meter calibration**: Multiplier factor for lux readings (default 1.0) — compensates for uncalibrated analog meters that read lower/higher than actual lux
- **Randomize plant of the day**: Button in Location section. Saves a custom seed to `ApiKeyStore` and refreshes widgets with a new randomly selected plant.
- **Appearance**: Season theme selector — Auto (follows seasons based on hemisphere), or manual Spring/Summer/Autumn/Winter override; **theme mode** dropdown — Auto (follow system), Always Light, or Always Dark (`ApiKeyStore.getThemeMode` / `setThemeMode`, applied via `MainActivity.themeOverride`)
- **Languages**: Main language and local name language selection
- **Fertilizers**: CRUD for fertilizer products with NPK ratios (N·P·K), optional extras map, default selection, and archive support. Fertilizer dialog for adding/editing. Fertilization events can reference a specific product.
- **Plant Care APIs**: Registration links and credential fields for Open Plantbook (API key, `Authorization: Token` header) and Trefle (API key, `?token=` query param)
- **Refresh All Care Data**: Bulk refetch with linear progress bar and per-species status
- **Data Export**: Export full SQLite database file as backup
- **Data Import**: Restore from a previously exported database file (confirmation dialog warns of data replacement; app restart required after restore)
- **Developer**: Debug mode toggle (gates debug log access), reset skipped care data

### Species Explorer
- Accessible from plant list top bar
- **Stats bar**: Total species, plants, regions, families
- **Four tabs** (grouping filter only visible on Gallery tab):
  - **Gallery**: Species cards with remote API images (Coil disk-cached), common/scientific name, origin, care badges (light, humidity, temp, moisture, pH). Groupable by region or family.
  - **Care Comparison**: Horizontal bar charts for light (lux), DLI (mol/m²/d), temperature, humidity, soil moisture, pH across species with actual measurement dots (green = in range, red = out of range). Bloom months calendar heatmap.
  - **Origins Map**: Interactive world map (Compose Canvas, SVG-derived polygon data). Tap continents to filter species. Tap species cards below map to highlight their origin regions on the map (selected card gets primary border).
  - **Discover**: Local-first plant recommender powered by bundled houseplant catalog + OpenPlantbook enrichment + Gemini Nano top pick.
    - Two input modes: "Fill from room" (auto-populates sliders from average measurements of plants in a selected room) or manual controls
    - Light range slider (Low → Bright), humidity range slider (Dry → Humid), min temperature slider, pet-safe toggle. Range sliders enforce contiguous selection.
    - Searches a bundled catalog of ~3300 deduplicated houseplant species (from Xiaomi Flower Care / vrachieru/plant-database) with real lux, humidity %, and temperature thresholds — instant, offline, no API key required
    - Bundled 128×128 JPEG thumbnails (~14MB) for nearly all species; cultivar variants (e.g. 22 Hibiscus colours) collapsed into a single entry with variant count shown
    - Rich bundled care data per species: blooming season, colours, size, soil, sunlight, watering, fertilization, pruning — no API call required
    - **Name search**: catalog matches include species already in the collection; owned rows show an **"In your collection"** badge and styling (`DiscoverResult.isOwned`). Parameter-based discovery (`Find Plants`) continues to exclude owned species so recommendations stay novel.
    - Results shown immediately with thumbnail and care summary. "Shuffle" button loads a fresh random set from the same query.
    - Tapping a result opens a detail bottom sheet with full care info and a "Search images online" button (opens Google Images in browser)
    - Gemini Nano generates a "Top Pick" recommendation, considering the origin diversity of existing plants in the selected room (if origins are homogeneous, it prioritizes matching regions)
    - Pet-safe toggle can use bundled **PlantSmart-enriched** catalog toxicity (`petToxic`, `toxicAnimals`, severity/symptoms on entries) where present; AI top pick still respects pet-safe preference
    - Result cards surface toxicity / pet-toxicity badges when enrichment exists; detail sheet expands severity and symptoms
    - Result cards show image, names, family, care summary, variant count for collapsed cultivars

### Insights (formerly Collection Report)
- Accessible from plant list top bar (chart icon)
- **Tabbed interface** using `PrimaryScrollableTabRow` with four tabs: Overview, Rooms, Trends, Projections
- The legacy `CollectionReportScreen` has been removed; Insights is the sole analytics surface

#### Overview Tab
- **Stats header**: Total plants, health score (% of readings in care range), AI-generated "collection personality" flavor text (Gemini Nano)
- **Trend highlights**: Auto-surfaced insights from other tabs (rising water demand, active growth, care streaks, survival rate)
- **Milestones tile**: Clickable tile showing reached/total count, navigates to Milestones screen
- **Room suitability highlights**: Top 3 rooms ranked by suitability percentage; tap switches to Rooms tab
- **Watering Discipline**: Per-plant average days between waterings with consistency score (Clockwork/Regular/Irregular based on standard deviation), co-watered group detection
- **Seasonal Care**: Bloom months strips and repotting urgency chips per species, last repotted dates; **seasonal care summary** (#54) comparing activity and outcomes year-over-year where data exists
- **Diversity**: Unique species/families/regions, growth rates, categories (wrapping layout)
- **Direction Heatmap**: Compass rose showing plant count per window direction
- **Breakdowns**: Toxicity, soil type, pot diameter, time since last repotting

#### Rooms Tab
- **Room comparison**: Normalized horizontal bars comparing all rooms across temperature, humidity, light, moisture, and suitability (only shown when multiple rooms exist)
- **Indoor vs outdoor delta**: Average difference card when both indoor and outdoor rooms exist
- **Room climate cards**: Per-room expandable dashboard with:
  - Climate gauges for temperature, humidity, light, moisture
  - Suitability score with progress bar (green/amber/red) and in-range fraction
  - Window direction chips
  - Expanded: monthly climate history sparklines (temperature, humidity, light), per-reading-type breakdown with out-of-range plant names, spot-level microclimate detail (when multiple spots exist)
- **Move suggestions**: Cross-references plant light readings against species ranges across rooms; suggests relocating plants that would be in-range in a different room

#### Trends Tab
- **Care streaks & survival**: Current and best consecutive day streaks of care activity (watering or measuring), active vs archived plant counts and survival percentage
- **Activity heatmap**: Monthly heatmap of combined measurement + watering activity (up to 24 months)
- **Watering & moisture trends**: Per-plant sparkline of watering intervals over time with trend direction (% change) and current average; soil moisture sparklines with species range band overlay
- **Growth tracking**: Per-occupant height sparkline with growth velocity (cm/month), maturity progress bar (current height vs species max), active/dormant growth phase strips, collapsible height projections with ETA to max height; **growth vs pot size** buckets (#22) correlating velocity with pot diameter bands
- **Bloom history & calendar**: Recent bloom cycles with bud-to-bloom and bloom duration in days; expected vs actual dual-strip bloom calendar per species with mismatch highlighting; **bloom frequency trend** (#29) — blooms-per-year trend lines per species
- **Water analysis** (expandable): Over/underwatering alert chips, seasonal water demand bars, dry-down decay rates (fastest/slowest), pot size vs watering interval, soil type vs moisture retention, fertilization cadence per plant; **fertilizer composition** summary — product usage overview and qualitative composition insights vs species fertilization/soil notes (`FertilizerCompositionInsight`, `FertilizerProductUsage` in `InsightsViewModel`)
- **Environmental trends** (expandable): Per-room temperature and humidity sparklines, pH drift sparklines with species range bands, Pearson correlations (light↔growth, temperature↔watering, humidity↔moisture retention) with r values, monthly health score history sparkline; **light seasonal pattern** (#34) — month-by-month room light vs reference DLI bands
- **Care patterns** (expandable): Care intensity ranking (composite score per plant), day-of-week and time-of-day bar charts for waterings and measurements
- **Neglect alerts**: Warning card for plants not measured/watered recently vs expected interval
- **Collection intelligence** (expandable): Recent activity timeline (last 5 events), species performance composite ranking, most photographed plants with bloom photo counts

#### Projections Tab
- **Workload summary**: Weekly watering count, average monthly measurement count, typical watering weekdays, projected watering days/week
- **Light gap alerts**: Per-plant low-DLI months with estimated DLI vs required; **Advisor** button jumps to that plant's detail for grow-light context (wired via `onNavigateToPlant` from `NavGraph`)
- **Watering forecast**: Per-plant estimated next watering date using weighted interval average, with urgency indicators (overdue/today/tomorrow/future); optional **weather note** per row when Open-Meteo forecast + plant context suggest skipping/extra water (`weatherNote` from `InsightsViewModel`)
- **Bloom calendar**: Species-level bloom month strips with current month highlighted, indicating whether each species has bloomed before
- **Repotting forecast**: Plants needing attention (overdue or due soon) based on time since last repot
- **Repotting planner**: Per-plant exact pot size, time since last repot, urgency indicator (green/yellow/red), grouped by pot size
- **Move suggestions**: Plant relocation recommendations based on light range analysis across rooms

### Milestones
- Accessible from Insights Overview tab via milestones tile (route: `AchievementsRoute`, screen: `MilestonesScreen` in `AchievementsScreen.kt`)
- Vertical list sorted by progress (closest to next tier at top)
- Each row: icon, name, description, star tier badges (★ per tier reached), progress bar with count
- Progress bars animate on entry; all milestones have infinite progression (next tier always available via repeating series)
- **Milestone types** (12 total, all with open-ended progression):
  - *Growing Collection*: Active plant count (1 / 5 / 10 / 25 / 50 / +50...)
  - *Dedicated Keeper*: Longest plant ownership in days (180 / 365 / 730 / 1825 / 3650 / +3650...)
  - *Hydration Station*: Total watering events (10 / 50 / 200 / 500 / 1000 / +1000...)
  - *Data Collector*: Total measurements logged (25 / 100 / 250 / 500 / 1000 / +1000...)
  - *Green Thumb*: Cumulative days of in-range readings across plants (7 / 30 / 90 / 365 / +365...)
  - *World Gardener*: Distinct regions represented (2 / 4 / 6 / 8 / +8...)
  - *Botanical Diversity*: Distinct plant families (3 / 5 / 10 / 15 / +15...)
  - *Species Collector*: Species with multiple plants (1 / 3 / 5 / 10 / +10...)
  - *Seasonal Dedication*: Distinct year-seasons with measurements (4 / 8 / 16 / 32 / +32...)
  - *Repotting Champion*: Plants repotted (1 / 5 / 10 / 25 / +25...)
  - *Plant Paparazzi*: Total plant photos (5 / 20 / 50 / 100 / +100...)
  - *Consistent Observer*: Distinct months with measurements (6 / 12 / 24 / 48 / +48...)
- Repotting not auto-triggered during new plant creation; only editing an existing plant's pot dimensions sets the repotted date

### Widgets (Glance)
- **Small (1×1)** (`SmallWateringWidget`): Count of plants needing water, else days to next watering, else "All happy!" with emoji. Tap opens app.
- **Large (1×3+)** (`LargeWateringWidget`): Horizontal strip with deterministic plant-of-the-day (`WidgetDataProvider.pickPlantOfDay`). `SizeMode.Responsive` with three breakpoints:
  - Compact (narrow): watering badge only
  - Medium: thumbnail photo (with EXIF rotation handling) + plant name + origin continent(s) + watering badge
  - Full (wide): thumbnail + name + scientific name + care summary + watering badge
  - Tap deep-links to plant detail via `MainActivity.EXTRA_PLANT_ID`
- `WidgetDataProvider` computes watering backlog, rooms needing water, plant of day, and seasonal widget colors from `seasonColorScheme` + user hemisphere
- **Birthday override**: If a plant has an acquisition anniversary today, it becomes the plant-of-the-day (longest ownership wins ties). Party hat overlay shown on thumbnail when `isBirthday`.
- **Randomize plant of the day**: Settings button saves a custom seed to `ApiKeyStore`, triggering `WidgetUpdater.updateAllWidgets` to pick a new random plant.
- `WidgetUpdater.updateAllWidgets` refreshes both widget classes via `GlanceAppWidgetManager`
- Widgets update after app changes

### Notifications
- **Watering reminder** (`WateringReminderWorker`): Daily unique periodic work, first run scheduled ~09:00. Counts plants due/overdue via `PlantRepository.getNextWateringEstimate`. Before notifying, refreshes **Open-Meteo short-range forecast** (`OpenMeteoClient.fetchForecast`) and appends qualitative weather lines (e.g. rain skip, heat wave) via `WateringWeatherNotes`. Notification channel `watering_reminders`, title "Frond".
- **Frost alert / move inside** (`FrostAlertWorker`): Weekly unique periodic work. Uses `OpenMeteoClient.getStoredMonthlyTemps`, checks outdoor plants' species `minTempC` against next month's historic low. Notifies once per cooling season via `SharedPreferences` throttle (`frost_alert_prefs`).
- **Warm alert / move outside**: Same worker triggers when two consecutive months have historic lows above species `minTempC`. Only triggers once per warming season.
- **Cold warning on detail page**: Outdoor plants show a warning card when current or upcoming month's average low is below the species' minimum temperature, even if the notification was missed.
- **Seasonal low-light warning on detail page**: Projects the plant's estimated DLI across all 12 months using the latest lux reading, latitude, window direction, and daylight hours. Shows a warning card naming the months where DLI falls below species minimum. Uses error styling if the current month is affected (active problem), tertiary styling if it's a future concern (advance warning).
- **Plant birthday** (`BirthdayNotificationWorker`): Daily periodic work at ~08:00. Checks `Plant.acquiredAt` (falling back to `createdAt`) for anniversary matches. Notification channel `plant_birthdays`. Shows "Happy birthday to your {name}! {N} years in your collection today." Party hat overlay on list thumbnails and detail badge.
- Tapping any notification opens the app
- Notification permission requested on first launch

### Debug Log Screen
- Accessible via plant list title tap when Debug Mode is enabled
- Shows raw `AuditLog` and `AiDiagnosisLog` entries

## Data Model
- **Species**: Shared scientific data — scientific name, common name, `careAliasName`, toxicity, local names (multi-language map), family, category, growth rate, native region, bloom months. Care ranges: light (lux), DLI (mol/m²/d), humidity (%), temperature (°C), soil moisture (%), pH. Pet-toxicity enrichment (PlantSmart-linked catalog + DB): `petToxicAnimals`, `toxicitySeverity`, `toxicitySymptoms` (stored as text; symptoms may be comma-separated). API metadata: image URL, Trefle/Plantbook fields, `careDataFetchedAt`, `careDataSkipped`.
- **Plants**: Per-pot data — speciesId FK, locationId FK, soil type, pot details (diameter, depth, outer pot description), `potGroupId`, `potName`, description (`notes`), **`placement`** (optional placement-style tag for lighting/heuristics), watering/fertilization timestamps, last repotted date, acquired date, archival fields (`archivedAt`, `archiveReason`, `archiveCause`), `createdAt`/`updatedAt`. Multiple plants can reference the same species.
- **PlantOccupants**: Per-occupant within a pot — plantId FK, speciesId FK, acquired/archived dates, archive reason/cause. Enables multi-plant pot tracking.
- **OccupantEvents**: Per-occupant timeline events — type (`HEIGHT`, `BUD_APPEARED`, `BLOOMED`, `FLOWER_ENDED`, `NOTE`), timestamp, optional value (height in cm) and notes. Height and flowering are tracked here, not on measurements or watering events.
- **PlantPhotos**: Multiple per plant, stored as internal file paths. EXIF capture date (`takenAt`) extracted on import for chronological sorting. Optional `occupantId` for per-occupant photo assignment.
- **WateringEvents**: Per-plant history of watering and fertilization (type: `WATERED`/`FERTILIZED`), with optional `fertilizerId` FK linking to a specific fertilizer product.
- **Fertilizers**: Named fertilizer products with NPK ratios (nitrogen, phosphorus, potassium), optional extras map (`Map<String,Float>`), `isDefault` flag, `isArchived` flag. Display name format: "Name (N·P·K)".
- **Measurements**: Timestamped sensor logs — soil moisture, light, pH, air temp, soil temp, humidity, notes. Height column was removed in migration 5→6 (moved to OccupantEvents).
- **Locations**: Room + spot + `isOutdoors` flag, `sunExposure`, `windowDirection`, `lastRoomMeasuredAt` timestamp. Display name: "Room · Spot" or just "Room".
- **AuditLog**: Macro events only (plant created/updated/archived/unarchived, measurements added)
- **AiDiagnosisLog**: Prompt/response pairs from AI diagnosis, per-plant, with optional image flag
- **Database version**: 14, with explicit Room migrations for all schema changes (no destructive fallback). Schema exported for migration tooling. Recent migrations: 9→10 adds `plants.placement`; 10→11 adds species pet-toxicity columns; 11→12 adds `measurements.isRawLightReading`; 12→13 created `leaf_measurements` table (OpenCV experiment); 13→14 dropped `leaf_measurements` table (OpenCV reverted).

## Design Decisions
- Species data is shared: editing species fields on one plant updates all plants of that species
- Photos copied to internal storage (persist beyond gallery changes); optional per-occupant assignment via `occupantId`
- Height and flowering events tracked per-occupant (OccupantEvents), not per-plant — enables multi-occupant pots
- Watering/fertilization tracked per-plant in dedicated table (not audit log); fertilization events can optionally reference a Fertilizer product
- Audit log reserved for macro events (plant lifecycle, not individual waterings)
- Archival captures reason (given away, died, other) and optional cause (suspected cause of death)
- Archived plants shown in greyscale at bottom of list, not hidden
- Toxicity stored as enum name in DB (`Toxicity` Kotlin enum), displayed via string resources for translation readiness
- Pot details: diameter (primary), depth, outer pot description, `potGroupId` for multi-plant pot grouping, `potName` for display
- Seasonal color palettes (spring=green/lilac, summer=golden/warm-green, autumn=amber/brown, winter=teal/silver); season determined by hemisphere + month. User can override in Settings. Widget colors also follow the seasonal theme.
- Navigation transitions: slide + fade between screens (300ms). Degrades gracefully when system animations are disabled.
- Light meter calibration: user-configurable multiplier (default 1.0x) applied to all lux readings before comparison against species ranges and DLI calculations.
- Error/warning color is teal (distinct shade, paired with icons/messages for visibility)
- No authentication needed
- Database version 11 is the current production schema (v1 was baseline); schema exported for migration tooling. No destructive fallback — all changes require explicit Room migrations.
- Migrations 1→11 cover: soil/pot normalization, potGroupId, careAliasName, occupants + occupant_events + photo occupantId + potName, height column migration, sunExposure, windowDirection + lastRoomMeasuredAt, fertilizers table + fertilizerId FK + performance indexes, **`plants.placement`**, **species pet-toxicity text columns**
- minSdk 36 (Android 16) — targets latest platform; required for Gemini Nano features
- Room display order persisted via `ApiKeyStore.getRoomOrder` for user-customizable plant list sorting
- Locations have per-room `windowDirection` and `sunExposure` fields in addition to the global primary window direction in Settings

## AI / Smart Features
- **Health Check (Beta)**: On-device Gemini Nano via ML Kit Prompt API for image-based plant diagnosis and two-pass text-based symptom analysis. Results logged per-plant. Device capability check with clear messaging for unavailable/downloading states.
- **Collection Personality**: Gemini Nano generates "flavor text" describing the collection's character in the Insights Overview tab.
- **Discover Top Pick**: Gemini Nano generates a personalized plant recommendation in the Species Explorer Discover tab, considering the origin diversity of existing plants in the selected room.
- **Nano model management**: `PlantTrackerApp` launches `GeminiNanoHelper.downloadIfNeeded()` on a background coroutine at startup. `ensureAvailable()` triggers download (~100-300MB) managed by the system AI Core service.
- **Local name lookup**: Wikidata API query using scientific name to retrieve common names in all available languages. Results cached on the species record.
- **Scientific name lookup**: Browser-based Wikipedia search from common name; verification link for entered scientific name.
- **Species autocomplete**: Dual-source autocomplete — user's existing collection + bundled catalog of ~3300 houseplant species with thumbnails for instant offline suggestions.
- **Care data**: Local-first from bundled catalog (lux ranges, temp, humidity, soil moisture, blooming, sunlight/watering/fertilization/pruning notes, auto-generated description). Open Plantbook (API key) and Trefle (API key) enrich with DLI, pH, growth rate, and high-res images as a fallback. Auto-fetch on new plant creation; skip mechanism with long-press; bulk refetch from Settings with rate limiting.

## Light Units Note
Open Plantbook provides two light fields per species:
- **`min/max_light_lux`**: Instantaneous lux values — directly comparable to a handheld light meter reading
- **`min/max_light_mmol`**: Encoded photon flux values, convertible to Daily Light Integral (DLI, mol/m²/d)

The app provides a dedicated **Light Analysis Card** on the plant detail screen with three visualization layers:

1. **Lux Bar**: Horizontal bar with dynamic scale (auto-sizes to fit species range, estimated peak, and raw reading with 15% headroom). Species range shown as a shaded band, estimated daily peak as a dot (green = in range, red = out). Peak is estimated using directional light curves for all 8 compass directions (S, N, E, W, SE, SW, NE, NW) based on reading time of day. Cardinal directions use distinct curve shapes (south=sine, east=morning-skewed, west=afternoon-skewed, north=flat); intercardinal directions are composites of their two adjacent cardinals.

2. **DLI Bar**: Horizontal bar (0–20 mol/m²/d scale) with three layers:
   - Species DLI range (from API `mmol` values converted via ratio heuristics)
   - Typical houseplant reference band scaled by species light category (low-light <4: 1–4, medium 4–8: 3–8, high-light >8: 6–14 mol/m²/d)
   - Estimated DLI dot with ±15% uncertainty whiskers
   - Warning threshold marker at 50% of species minimum DLI

3. **Monthly Projection Strip**: 12 boxes (Jan–Dec) showing projected DLI status per month:
   - Green = adequate (≥minDli), Amber = marginal (50–100% of minDli), Red = insufficient (<50%)
   - Current month highlighted with a border; summary text for problem months

Daylight hours are calculated from user latitude using a solar declination model. Indoor window transmission (~50%) is applied for non-outdoor locations.

## Future Ideas / TODOs

### Features
- **DONE — Grow-light advisor + placement**: Plant detail Light Analysis card exposes **Grow-light advisor** (`GrowLightAdvisor`); placement dropdown on edit saves `Plant.placement`. Insights light-gap rows include **Advisor** navigation to the plant.
- **Discover enrichment — Wikipedia houseplant list** (low priority): Scrape/parse the Wikipedia "List of houseplants" article to build a curated allowlist of ~400 species commonly grown indoors. Could be used to tag or boost-rank catalog entries in Discover results. The bundled ~3300 species catalog includes outdoor/garden plants; this would help surface the most relevant indoor species. Low priority since the catalog already works well.
- **DONE — PlantSmart pet toxicity in catalog**: Bundled catalog + DB species rows carry pet-toxicity fields (`petToxic`, `toxicAnimals`, severity/symptoms); Discover and Species Explorer show badges; detail sheet uses enriched entries. Maintenance script: `scripts/enrich_plantsmart.py`.
- **DONE — Discover name search shows owned species**: Name search lists owned species with **In your collection** styling; parameter-based discovery still excludes owned plants.
- **Propagation tracking**: Track cuttings, divisions, and offsets as child plants linked to their parent. Timeline of propagation events (cutting taken, rooted, potted up) with success/failure tracking. Milestone: "Plant Parent" for successful propagations.
- **Pest & disease log**: Structured log of pest sightings and treatments (pest type, treatment product, dates, resolved flag). Could feed into the AI diagnosis to surface recurring patterns and seasonal pest risks. Insights card: "Pest season forecast" based on historical sighting months.
- **Watering method tracking**: Differentiate between top-watering, bottom-watering, and misting. Correlate method with moisture retention curves in the Insights water analysis section.
- **QR code plant tags**: Generate and print QR codes per plant/pot. Scanning opens the plant detail screen directly. Useful for large collections where scrolling the list is slow.
- **Seasonal care schedule** — **DONE (read-only card)**: `SeasonalScheduleCard` on plant detail aggregates catalog notes, bloom/growth signals, and seasonal watering stats into quarter buckets. **Still future**: user-editable templates per species, WorkManager push reminders for seasonal tasks.
- **Photo timeline / time-lapse view**: Chronological photo gallery per plant showing visual growth over time. Side-by-side comparison mode for before/after. Uses EXIF `takenAt` already extracted.
- **Shared collections / plant swap**: Export a plant's full profile (species, photos, care data, measurements) as a shareable file or link. Import into another Frond instance. Not multi-user sync — just one-way sharing for plant swaps, gifts, or moving plants between households.
- **DONE — Weather-aware watering**: `OpenMeteoClient.fetchForecast` + `WateringWeatherNotes` drive optional lines in watering reminders (`WateringReminderWorker`), Insights watering forecast rows (`weatherNote`), and shared forecast caching.
- **DONE — Fertilizer composition insights**: Trends tab Water Analysis shows qualitative composition + product usage (`FertilizerCompositionInsight`, `FertilizerProductUsage`). Dosage per plant remains unmodeled by design.
- **Soil moisture sensor Bluetooth integration**: Read from Xiaomi Flora / Flower Care BLE sensors directly. The bundled catalog already uses Xiaomi's plant database; sensor readings could auto-populate measurements.

### Known Issues
- **Multi-plant pot handling**: The pot/occupant data model is in place (PlantOccupant, OccupantEvent) but the UI for managing multiple occupants per pot needs testing and polish. Likely bugs around: adding/removing occupants, photo assignment to occupants, height/flowering event routing when multiple occupants exist, and the plant list display for multi-occupant pots.
- **Legacy CollectionReport code**: Removed. `CollectionReportScreen`, `CollectionReportViewModel`, and `CollectionReportRoute` were deleted, `onCollectionReport` renamed to `onInsights`.

### UX Improvements
- **Nano model download feedback**: When Gemini Nano status is `DOWNLOADABLE` and the app triggers a download via `ensureAvailable()`, show a toast or inline message informing the user that the AI model is downloading (~100-300MB). The download is managed by the system AI Core service and continues in the background regardless of app state, but currently there is no visible indication to the user that a download was triggered or is in progress. Consider showing download progress if the ML Kit API exposes it.
- **DONE — Batch measurement entry**: From `RoomMeasurementDialog`, **Save & Batch Measure** opens `BatchMeasurementSheet` — horizontal pager over plants in the room, shared timestamp, per-plant fields, summary when complete.
- **Undo for watering/fertilizing**: Snackbar with undo action after the tap/long-press gesture, instead of relying solely on the cooldown timer. Especially important because accidental long-press (fertilize) is harder to notice.
- **Onboarding flow**: First-launch walkthrough explaining the key gestures (tap to water, long-press to fertilize), how to add a first plant, and prompting for notification permission with context.
- **DONE — Dark mode manual toggle**: Settings **Appearance** includes `ThemeModeDropdown` (Auto / Light / Dark) persisted in `ApiKeyStore`; `MainActivity.themeOverride` applies immediately alongside seasonal palettes. OLED true-black variant remains a future idea.

### Insights — Remaining Backlog (from `docs/INSIGHTS_BACKLOG.md`)
- **DONE — #22 Growth vs Pot Size**, **#29 Bloom Frequency Trend**, **#34 Light Level Seasonal Pattern**, **#54 Seasonal Care Summary** — implemented on Trends / Overview / Projections (see `InsightsViewModel` + `InsightsScreen`).
- **#23 Growth Spurts and Stalls**: Individual spurt/stall alerts (partial — phase detection captures dormancy but not short-term events)
- **#50 New Plant Success Rate**: Track first-90-day performance of new additions
- **#51 Collection Diversity Over Time**: Periodic snapshots of diversity metrics
- **#53 AI Diagnosis Patterns**: Aggregate health check AI results to surface recurring issues
- **#56 Seasonal Move Planner**: Outdoor temperature forecasting to plan seasonal plant moves (OpenMeteo monthly temps are already stored; needs UI + recommendation logic)

### Creative / Delight
- Progress bar as a row of small plant icons that "grow" (unfurl a leaf) as each species is fetched
- Water droplet animation on card when watering is confirmed
- Subtle celebration when all plants are watered for the day (confetti of tiny leaves, or bounce animation)
- Illustrated empty states: wilting plant for "no readings yet", magnifying glass over leaf for "no care data", seed in soil for "no plants yet"
- Seasonal transition animation when the app theme changes (brief leaf-fall for autumn, snowflake drift for winter, blossom for spring)
- **Plant birthday celebrations**: On a plant's acquisition anniversary:
  - **Notification**: "Happy birthday to your Monstera! 2 years in your collection today." Sent via a WorkManager check (daily, same as watering reminders). Uses `Plant.acquiredAt` month+year to determine anniversary.
  - **Party hat overlay on plant photo**: A small illustrated party hat drawn partially overlapping the top edge of the plant's thumbnail image, giving a playful "clipart slapped on top" feel where the hat's tip extends above the image boundary. **Technical note**: Compose `drawWithContent` or a `Box` with negative offset can position a sprite outside the bounds of a sibling composable, but this may clip against parent containers depending on `clipToBounds` settings. If clipping outside the image bounds proves problematic with the card layout, fall back to a smaller hat placed fully inside the image borders (still fun, just contained). The hat sprite could be a simple vector drawable — colorful striped cone with a pom-pom and elastic strap.
  - **Widget integration**: On a plant's birthday, guarantee it becomes the plant-of-the-day in the large widget (override the deterministic `pickPlantOfDay` logic), also with the hat overlay. If multiple plants share a birthday, rotate or pick the oldest.
  - **Milestone tie-in**: "Dedicated Keeper" milestone already tracks longest ownership. Birthdays could surface a small inline badge on the plant detail screen too (e.g. "1 year today!" ribbon below the photo gallery).

### App Identity (requires manual work)
- **App name**: Frond (chosen)
- **App icon ideas**:
  - Three silhouettes of different plant shapes (snake plant, succulent, trailing pothos) in brand green on light background
  - Single stylized leaf with small water droplet inside a rounded square
  - Minimalist pot with three different leaf shapes emerging
  - Circular badge with cross-section view: soil at bottom, roots, and a small sprout
- **Splash screen**: Match icon, centered on pastel green background; optional animation of plant outlines "growing" upward (~300ms). App loads in parallel — splash shows for animation duration or until app is ready, whichever is longer. The plant "growing" animation could be reused from a fancy progress indicator on the Settings refresh-all-care-data flow.

### Future: Computer Vision (OpenCV) — Reverted, Notes Preserved

OpenCV 4.9 was integrated and explored for leaf analysis and growth comparison features. It was removed (migration 13→14 dropped the `leaf_measurements` table) because:
- Too noisy for real-world plant photos without controlled lighting
- Heavy dependency (~50 MB) for limited value
- Reference object calibration (coins, cards) was unreliable in practice
- On-device ML Kit was not working despite device support

**Explored features (shelved for future investigation)**:
- **Leaf contour detection**: `ContourDetector` used Canny edge detection + contour finding to isolate individual leaves. Auto-detected reference objects (coins, cards) for scale calibration. User could tap to manually select leaf/reference contours.
- **Color health analysis**: `ColorAnalyzer` computed HSV color distribution within a contour — green/yellow/brown ratios, health score, dominant color description. Could detect chlorosis (yellowing) and necrosis (browning).
- **Growth comparison via image alignment**: `ImageAligner` used ORB feature matching + homography to align two photos of the same plant taken at different times. Generated difference overlay highlighting new growth (green) vs lost area (red).
- **Leaf measurement persistence**: `LeafMeasurement` entity stored area (px and mm²), perimeter, HSV means, color ratios, health score, reference object, and scale factor per photo.

**Potential future approaches** (if revisited):
- Train a custom TensorFlow Lite model on user-labeled leaf data (measure + tag manually, then train)
- Use CameraX + ML Kit object detection instead of OpenCV contour detection
- Explore simpler color histogram analysis without full OpenCV dependency
- Separate companion app for computer vision experiments to keep the main app lightweight
