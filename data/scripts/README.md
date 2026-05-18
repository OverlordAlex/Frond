# Data Processing Scripts

## Source Data

The plant catalog is built from the [vrachieru/plant-database](https://github.com/vrachieru/plant-database) repository, which provides per-species JSON files with care parameters, images, and maintenance info sourced from Xiaomi Flower Care.

To set up the source data:

```bash
git clone --depth 1 https://github.com/vrachieru/plant-database.git data/source/plant-database
```

## Rebuilding the Catalog

```bash
python3 data/scripts/build_catalog.py
```

This reads all ~5500 source JSON files, deduplicates cultivar variants into grouped entries, extracts thumbnail images, and produces:

- `app/src/main/assets/houseplant_catalog.json` -- the bundled catalog (~3300 species)
- `app/src/main/assets/thumbs/*.jpg` -- base64-decoded thumbnail images

Use `--no-thumbs` to skip thumbnail extraction (faster for testing).

## What the script does

1. Reads every `*.json` file from `data/source/plant-database/json/`
2. Groups entries by base species name (strips cultivar suffixes like `'Cheerleader Baby Pink'`)
3. Uses the base species entry as the canonical data source
4. Records variant count and variant display names in `variants` and `variantNames` fields
5. Extracts the base64-encoded image from each base entry as a thumbnail JPG
6. Writes the final catalog as compact JSON
