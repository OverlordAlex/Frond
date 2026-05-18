#!/usr/bin/env python3
"""
Build plantsmart_toxicity.json by combining multiple pet toxicity data sources
and cross-referencing with houseplant_catalog.json.

Sources (priority order):
  1. PlantSmart API  — detailed pet toxicity with severity + symptoms
  2. ASPCA (NGH14)   — toxic-to-dogs/cats list with clinical signs
  3. Genus inference  — if a genus has known toxic species, flag relatives

Output: app/src/main/assets/plantsmart_toxicity.json
  Each entry: { pid, toxic, toxicAnimals, severity, symptoms }

Usage:
    python3 scripts/enrich_plantsmart.py
"""

import json
import os
import urllib.request
from collections import defaultdict

PLANTSMART_URL = "https://plantsm.art/api/plants.json"
ASPCA_URL = "https://ngh14.github.io/pet-poisonous-plant/poisonousPlant.json"
CATALOG_PATH = "app/src/main/assets/houseplant_catalog.json"
OUTPUT_PATH = "app/src/main/assets/plantsmart_toxicity.json"

UA = {"User-Agent": "PlantTracker/1.0"}


def fetch_json(url):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode())


def normalize_sci(name):
    return name.strip().lower()


def genus_of(name):
    parts = name.split()
    return parts[0] if parts else name


def base_binomial(name):
    """Return genus + species, stripping subspecies/cultivar suffixes."""
    parts = name.split()
    if len(parts) >= 2:
        return " ".join(parts[:2])
    return name


def main():
    script_dir = os.path.dirname(os.path.abspath(__file__))
    project_root = os.path.dirname(script_dir)
    catalog_file = os.path.join(project_root, CATALOG_PATH)
    output_file = os.path.join(project_root, OUTPUT_PATH)

    with open(catalog_file, "r") as f:
        catalog = json.load(f)
    catalog_pids = {normalize_sci(e["pid"]) for e in catalog}
    print(f"Loaded {len(catalog_pids)} catalog species")

    # ── 1. PlantSmart ──────────────────────────────────────────────────
    print(f"\nFetching PlantSmart from {PLANTSMART_URL}...")
    try:
        plantsmart_raw = fetch_json(PLANTSMART_URL)
        print(f"  Downloaded {len(plantsmart_raw)} entries")
    except Exception as e:
        print(f"  WARN: PlantSmart fetch failed: {e}")
        plantsmart_raw = []

    ps_by_name = {}
    for entry in plantsmart_raw:
        name = normalize_sci(entry.get("name", ""))
        if name and entry.get("animals"):
            animals = entry["animals"]
            if isinstance(animals, str):
                animals = [a.strip() for a in animals.split(",")]

            raw_symptoms = entry.get("symptoms", [])
            symptoms = []
            for s in raw_symptoms:
                if isinstance(s, dict):
                    symptoms.append(s.get("name", ""))
                elif isinstance(s, str):
                    symptoms.append(s)
            symptoms = [s for s in symptoms if s]

            severity_raw = entry.get("severity")
            if isinstance(severity_raw, dict):
                severity = severity_raw.get("label", severity_raw.get("slug", "unknown"))
            elif isinstance(severity_raw, str):
                severity = severity_raw
            else:
                severity = "unknown"

            ps_by_name[name] = {
                "animals": animals,
                "severity": severity,
                "symptoms": symptoms,
            }

    # ── 2. ASPCA (NGH14) ───────────────────────────────────────────────
    print(f"\nFetching ASPCA data from {ASPCA_URL}...")
    try:
        aspca_raw = fetch_json(ASPCA_URL)
        print(f"  Downloaded {len(aspca_raw)} entries")
    except Exception as e:
        print(f"  WARN: ASPCA fetch failed: {e}")
        aspca_raw = []

    aspca_by_name = {}
    for entry in aspca_raw:
        sci = normalize_sci(entry.get("scientificName", ""))
        if not sci:
            continue
        animals = entry.get("toxicity", [])
        if isinstance(animals, str):
            animals = [a.strip() for a in animals.split(",")]
        signs = entry.get("clinicalSigns", "")
        symptoms = [s.strip() for s in signs.split(",") if s.strip()] if signs else []
        principles = entry.get("toxicPrinciples", "")

        severity = "unknown"
        low_signs = signs.lower() if signs else ""
        low_princ = principles.lower() if principles else ""
        if any(w in low_signs for w in ["death", "fatal", "seizure", "cardiac"]):
            severity = "Critical"
        elif any(w in low_signs for w in ["difficulty breathing", "tremor", "collapse"]):
            severity = "Severe"
        elif any(w in low_signs for w in ["vomiting", "diarrhea", "drooling"]):
            severity = "Moderate"
        elif any(w in low_signs for w in ["irritation", "dermatitis"]):
            severity = "Mild"

        aspca_by_name[sci] = {
            "animals": animals,
            "severity": severity,
            "symptoms": symptoms[:6],
            "source": "ASPCA",
        }

    # ── 3. Build per-species toxicity ───────────────────────────────────
    # result[pid] = { toxic, toxicAnimals, severity, symptoms, source }
    result = {}

    for pid_lower in catalog_pids:
        base = base_binomial(pid_lower)

        # Try PlantSmart first (richer data)
        ps = ps_by_name.get(pid_lower) or ps_by_name.get(base)
        if ps:
            result[pid_lower] = {
                "pid": pid_lower,
                "toxic": True,
                "toxicAnimals": ps["animals"],
                "severity": ps["severity"],
                "symptoms": ps["symptoms"],
            }
            continue

        # Then ASPCA
        aspca = aspca_by_name.get(pid_lower) or aspca_by_name.get(base)
        if aspca:
            result[pid_lower] = {
                "pid": pid_lower,
                "toxic": True,
                "toxicAnimals": aspca["animals"],
                "severity": aspca["severity"],
                "symptoms": aspca["symptoms"],
            }
            continue

    direct_count = len(result)
    print(f"\nDirect matches: {direct_count}")

    # ── 4. Genus-level inference ────────────────────────────────────────
    # Collect known toxic genera from all matched species
    genus_tox = defaultdict(list)
    for pid, entry in result.items():
        genus_tox[genus_of(pid)].append(entry)

    # Also add genus data from ASPCA/PlantSmart entries that didn't match catalog
    for name, data in {**ps_by_name, **aspca_by_name}.items():
        g = genus_of(name)
        if g not in genus_tox:
            genus_tox[g].append({
                "toxicAnimals": data["animals"],
                "severity": data.get("severity", "unknown"),
            })

    genus_inferred = 0
    for pid_lower in catalog_pids:
        if pid_lower in result:
            continue
        g = genus_of(pid_lower)
        genus_entries = genus_tox.get(g)
        if not genus_entries:
            continue

        # Use the most common animals across the genus
        animal_counts = defaultdict(int)
        for ge in genus_entries:
            for a in ge.get("toxicAnimals", []):
                animal_counts[a] += 1
        animals = sorted(animal_counts, key=animal_counts.get, reverse=True)

        result[pid_lower] = {
            "pid": pid_lower,
            "toxic": True,
            "toxicAnimals": animals,
            "severity": "unknown (genus-inferred)",
            "symptoms": [],
        }
        genus_inferred += 1

    print(f"Genus-inferred: {genus_inferred}")
    print(f"Total toxic entries: {len(result)}")
    print(f"Coverage: {len(result)}/{len(catalog_pids)} ({len(result)/len(catalog_pids)*100:.1f}%)")

    # ── 5. Write output ────────────────────────────────────────────────
    output = sorted(result.values(), key=lambda x: x["pid"])
    with open(output_file, "w") as f:
        json.dump(output, f, indent=2)

    print(f"\nWrote {len(output)} entries to {output_file}")


if __name__ == "__main__":
    main()
