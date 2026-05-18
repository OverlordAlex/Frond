# Frond - Coding Standards

## Stack
- Kotlin 2.2.10 (AGP 9.2.0 built-in support)
- Jetpack Compose (BOM 2026.02.01) + Material3 + extended icons
- Room 2.8.4 (KSP 2.2.10) for persistence, with TypeConverters for complex types (`Map<String,String>` for local names, `Map<String,Float>?` for fertilizer extras)
- Navigation Compose 2.9.8 with type-safe routes (Kotlin Serialization)
- Coil 3.4.0 for image loading (with disk caching via coil-network-okhttp), `SingletonImageLoader.Factory` on `PlantTrackerApp`
- Glance 1.1.1 for home screen widgets (`SizeMode.Responsive` for large widget)
- ML Kit GenAI Prompt API 1.0.0-beta2 (Gemini Nano) for on-device AI
- WorkManager 2.10.1 for background notifications (watering reminders, frost alerts)
- AndroidX Security Crypto for EncryptedSharedPreferences (API key storage)
- ExifInterface for photo EXIF metadata (capture date, rotation)
- Open Plantbook API (API key, `Authorization: Token` header) and Trefle API (API key, `?token=` query param) for plant care data
- Open-Meteo archive API for monthly temperature and sunshine data; Open-Meteo **forecast** API for short-range weather (`OpenMeteoClient.fetchForecast`, cached per day for watering context)
- Wikidata API for multi-language local name lookup
- Single Activity architecture
- compileSdk 36 (minorApiLevel 1), minSdk 36, targetSdk 36 (Android 16)
- Java 11 compatibility, ProGuard minify + shrink resources for release

## Architecture
- MVVM: Composable → ViewModel → Repository → DAO → Room
- ViewModels expose StateFlow
- Repository centralizes data ops and audit logging
- Coroutines for async (viewModelScope)
- Workers (`CoroutineWorker`) for background scheduling (watering reminders, frost alerts), enqueued as unique periodic work from `PlantTrackerApp.onCreate`
- `PlantTrackerApp` (`Application` subclass): initializes database seeding, Gemini Nano download, widget color scheme, Coil image loader, and WorkManager workers

## Conventions
- Packages: `data/entity`, `data/dao`, `data/repository`, `data/api`, `ui/{feature}/`, `ai/`, `util/`, `notification/`
- Entities are data classes with Room annotations
- Relation POJOs (`PlantWithPhotos`, `OccupantWithDetails`) for embedded queries
- ViewModel factories as companion object functions
- `Long` epoch millis for timestamps
- Nullable fields for optional data
- Version catalog (`libs.versions.toml`) for all dependency versions
- Species data (names, toxicity, local names, care ranges, `careAliasName`) lives in a shared `Species` table; plant-specific data (location, pot, watering) lives on `Plant`; per-occupant data (height, flowering) lives on `OccupantEvent`
- API clients return nullable results on failure (no exceptions for expected failures)
- Widget data loaded via `WidgetDataProvider` with its own repository instance
- `ApiKeyStore` centralizes all SharedPreferences access (API keys via EncryptedSharedPreferences, UI prefs via plain prefs)
- Database schema version **11**; all migrations explicit (no destructive fallback); schema exported to `$projectDir/schemas` (includes `MIGRATION_9_10` `plants.placement`, `MIGRATION_10_11` species pet-toxicity columns)
- Custom Compose chart components in `InsightsCharts.kt` (`Sparkline`, `ActivityHeatmap`, `ClimateGauge`, `SuitabilityBar`, `BloomStrip`, `BloomCalendarDualStrip`, `InsightsBreakdownBarRow`)
- Utilities: `util/GrowLightAdvisor.kt` (placement-aware grow-light heuristics); catalog maintenance script `scripts/enrich_plantsmart.py` (PlantSmart toxicity merge for bundled JSON)
