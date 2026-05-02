# PlantTracker - Coding Standards

## Stack
- Kotlin (AGP 9.x built-in support)
- Jetpack Compose + Material3
- Room (KSP) for persistence, with TypeConverters for complex types
- Navigation Compose with type-safe routes (Kotlin Serialization)
- Coil 3 for image loading
- Wikidata API for multi-language local name lookup
- Single Activity architecture

## Architecture
- MVVM: Composable → ViewModel → Repository → DAO → Room
- ViewModels expose StateFlow
- Repository centralizes data ops and audit logging
- Coroutines for async (viewModelScope)

## Conventions
- Packages: `data/entity`, `data/dao`, `data/repository`, `ui/{feature}/`
- Entities are data classes with Room annotations
- ViewModel factories as companion object functions
- `Long` epoch millis for timestamps
- Nullable fields for optional data
- Version catalog for all dependency versions
- Species data (names, toxicity, local names) lives in a shared `Species` table; plant-specific data (location, pot, watering) lives on `Plant`
