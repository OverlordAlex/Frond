# Changelog

## [0.1.0] - 2026-05-02

### Initial Setup
**LLM Instructions**: Set up a Jetpack Compose Android app for personal plant tracking. Create Room database with tables for plants (photos, names, location, soil type, toxicity, pot size, notes, watering/fertilization timestamps), measurements (soil moisture, light, pH, height, temperatures, notes), locations, and audit log. Build three screens: (1) plant list with photo cards, water/fertilize buttons, and add FAB; (2) plant detail with read-only/edit/add modes plus timeline; (3) measurement entry for quick data capture. Use Navigation Compose with type-safe routes, MVVM, Coil for images, Material3 theming with plant-themed colors.
