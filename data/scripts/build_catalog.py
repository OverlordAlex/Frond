#!/usr/bin/env python3
"""
Build houseplant_catalog.json from the vrachieru/plant-database source.

Source: data/source/plant-database/json/*.json
Output: app/src/main/assets/houseplant_catalog.json
        app/src/main/assets/thumbs/*.jpg  (128x128 thumbnails)

Deduplication: Entries whose pid matches a base species (after stripping the
cultivar/variety suffix in single quotes) are collapsed into a single entry.
The resulting entry keeps the base species' data and gains:
  - variants: <int>   total count (including the base)
  - variantNames: [str]  display names of each cultivar

Usage:
    python3 data/scripts/build_catalog.py [--no-thumbs]
"""

import base64
import json
import os
import re
import sys
from pathlib import Path
from collections import defaultdict

PROJECT_ROOT = Path(__file__).resolve().parent.parent.parent
SOURCE_DIR = PROJECT_ROOT / "data" / "source" / "plant-database" / "json"
OUTPUT_JSON = PROJECT_ROOT / "app" / "src" / "main" / "assets" / "houseplant_catalog.json"
OUTPUT_THUMBS = PROJECT_ROOT / "app" / "src" / "main" / "assets" / "thumbs"

SKIP_THUMBS = "--no-thumbs" in sys.argv

VARIANT_RE = re.compile(r"^(.+?)\s+'[^']+'$")


def strip_variety(pid: str) -> str | None:
    m = VARIANT_RE.match(pid)
    return m.group(1).strip() if m else None


def load_source(path: Path) -> dict | None:
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:
        print(f"  WARN: skipping {path.name}: {e}", file=sys.stderr)
        return None


def extract_thumb(data: dict, slug: str) -> str | None:
    img = data.get("image", "")
    if not img or not img.startswith("data:image"):
        return None
    try:
        header, b64 = img.split(",", 1)
        raw = base64.b64decode(b64)
        fname = slug + ".jpg"
        out = OUTPUT_THUMBS / fname
        out.write_bytes(raw)
        return fname
    except Exception:
        return None


def build_entry(data: dict, thumb_file: str | None) -> dict:
    param = data.get("parameter", {})
    basic = data.get("basic", {})
    maint = data.get("maintenance", {})
    entry = {
        "pid": data["pid"],
        "name": data.get("display_pid", data["pid"]),
        "category": basic.get("category", ""),
        "origin": basic.get("origin", ""),
    }
    for field, key in [
        ("minLight", "min_light_lux"), ("maxLight", "max_light_lux"),
        ("minTemp", "min_temp"), ("maxTemp", "max_temp"),
        ("minHumid", "min_env_humid"), ("maxHumid", "max_env_humid"),
        ("minSoilMoist", "min_soil_moist"), ("maxSoilMoist", "max_soil_moist"),
    ]:
        val = param.get(key)
        if val is not None:
            entry[field] = val
    if thumb_file:
        entry["thumb"] = thumb_file
    for field, key in [
        ("blooming", "blooming"), ("color", "color"),
    ]:
        val = basic.get(key)
        if val:
            entry[field] = val
    for field, key in [
        ("size", "size"), ("soil", "soil"), ("sunlight", "sunlight"),
        ("watering", "watering"), ("fertilization", "fertilization"),
        ("pruning", "pruning"),
    ]:
        val = maint.get(key)
        if val:
            entry[field] = val
    return entry


def main():
    if not SOURCE_DIR.exists():
        print(f"ERROR: source not found at {SOURCE_DIR}", file=sys.stderr)
        print("Clone it: git clone --depth 1 https://github.com/vrachieru/plant-database.git data/source/plant-database")
        sys.exit(1)

    if not SKIP_THUMBS:
        OUTPUT_THUMBS.mkdir(parents=True, exist_ok=True)

    files = sorted(SOURCE_DIR.glob("*.json"))
    print(f"Found {len(files)} source files")

    groups: dict[str, list[tuple[str, dict]]] = defaultdict(list)
    for fp in files:
        data = load_source(fp)
        if not data or "pid" not in data:
            continue
        pid = data["pid"].strip().lower()
        base = strip_variety(pid)
        group_key = base if base else pid
        groups[group_key].append((pid, data))

    print(f"Grouped into {len(groups)} species")

    catalog = []
    for group_key, members in sorted(groups.items()):
        base_pid = group_key
        base_data = None
        for pid, data in members:
            if pid == base_pid:
                base_data = data
                break
        if base_data is None:
            base_data = members[0][1]

        slug = base_pid.replace(" ", "_").replace("'", "").replace('"', '')
        thumb = None
        if not SKIP_THUMBS:
            thumb = extract_thumb(base_data, slug)

        entry = build_entry(base_data, thumb)

        if len(members) > 1:
            entry["variants"] = len(members)
            variant_names = []
            for pid, data in sorted(members, key=lambda x: x[0]):
                display = data.get("display_pid", pid)
                if pid != base_pid:
                    variant_names.append(display)
            if variant_names:
                entry["variantNames"] = variant_names

        catalog.append(entry)

    OUTPUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    with open(OUTPUT_JSON, "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, separators=(",", ":"))

    print(f"Wrote {len(catalog)} entries to {OUTPUT_JSON}")
    total_variants = sum(e.get("variants", 1) for e in catalog)
    with_variants = sum(1 for e in catalog if e.get("variants", 1) > 1)
    print(f"  {with_variants} species have multiple variants (total {total_variants} entries)")
    print(f"  JSON size: {OUTPUT_JSON.stat().st_size / 1024:.0f} KB")


if __name__ == "__main__":
    main()
