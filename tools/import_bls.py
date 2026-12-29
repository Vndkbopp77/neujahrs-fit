#!/usr/bin/env python3
"""
Konvertiert eine offizielle Tabelle des Bundeslebensmittelschlüssels (BLS 4.0, CC BY 4.0,
Max Rubner-Institut: https://www.blsdb.de) im CSV-Format in eine kompakte `foods.json`
für Neujahrs-Fit.

Verwendung:
    python3 tools/import_bls.py pfad/zur/BLS_4_0.csv foods.json
"""
import csv
import json
import re
import sys
from pathlib import Path


def slugify(text: str) -> str:
    s = text.lower()
    for a, b in [("ä", "ae"), ("ö", "oe"), ("ü", "ue"), ("ß", "ss")]:
        s = s.replace(a, b)
    return re.sub(r"[^a-z0-9]+", "-", s).strip("-")[:48] or "food"


def to_float(val: str) -> float:
    if not val:
        return 0.0
    try:
        return max(0.0, float(str(val).strip().replace(",", ".")))
    except ValueError:
        return 0.0


def map_bls_group(code: str) -> str:
    if not code:
        return "Gerichte"
    mapping = {
        "B": "Brot & Frühstück", "C": "Beilagen", "D": "Brot & Frühstück",
        "E": "Beilagen", "F": "Gemüse & Obst", "G": "Gemüse & Obst",
        "H": "Snacks", "K": "Beilagen", "M": "Milch & Protein",
        "N": "Getränke", "P": "Getränke", "Q": "Öle & Soßen",
        "R": "Öle & Soßen", "S": "Snacks", "T": "Fleisch & Fisch",
        "U": "Fleisch & Fisch", "V": "Fleisch & Fisch", "W": "Fleisch & Fisch",
        "X": "Gerichte", "Y": "Gerichte"
    }
    return mapping.get(code[0].upper(), "Gerichte")


def convert_csv(csv_path: Path, out_path: Path) -> None:
    existing = []
    seen = set()
    if out_path.exists():
        data = json.loads(out_path.read_text(encoding="utf-8"))
        for item in data.get("foods", []):
            existing.append(item)
            seen.add(item["name"].strip().lower())

    with csv_path.open("r", encoding="utf-8-sig", newline="") as f:
        sample = f.read(4096)
        f.seek(0)
        delim = ";" if sample.count(";") > sample.count(",") else ","
        reader = csv.DictReader(f, delimiter=delim)
        if not reader.fieldnames:
            raise RuntimeError("Keine Spaltenköpfe gefunden.")

        def find_col(cands):
            for col in reader.fieldnames:
                low = col.lower()
                if any(c in low for c in cands):
                    return col
            return None

        col_code = find_col(["bls", "sbls", "code"])
        col_name = find_col(["lebensmittelbezeichnung", "name", "bezeichnung"])
        col_kcal = find_col(["energie (kilokalorien)", "kcal", "enercc"])
        col_p = find_col(["eiweiß", "protein", "ze"])
        col_c = find_col(["kohlenhydrate", "cho", "zk"])
        col_f = find_col(["fett", "fat", "zf"])
        if not (col_name and col_kcal):
            raise RuntimeError(f"Pflichtspalten Name/kcal fehlen. Gefunden: {reader.fieldnames}")

        added = 0
        for row in reader:
            name = (row.get(col_name) or "").strip()
            if not name or name.lower() in seen:
                continue
            code = (row.get(col_code) or "").strip() if col_code else ""
            existing.append({
                "id": f"bls-{code.lower()}" if code else f"bls-{slugify(name)}-{added}",
                "name": name,
                "cat": map_bls_group(code),
                "kcal": round(to_float(row.get(col_kcal, "0"))),
                "p": round(to_float(row.get(col_p, "0")), 1) if col_p else 0.0,
                "c": round(to_float(row.get(col_c, "0")), 1) if col_c else 0.0,
                "f": round(to_float(row.get(col_f, "0")), 1) if col_f else 0.0,
                "unit": "Portion",
                "unitG": 100
            })
            seen.add(name.lower())
            added += 1

    out_obj = {
        "version": "0.9.5-bls",
        "info": f"Neujahrs-Fit Lebensmittel-Datenbank ({len(existing)} Einträge, inkl. BLS 4.0 CC BY 4.0)",
        "foods": existing
    }
    out_path.write_text(json.dumps(out_obj, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"Fertig! {added} neue Einträge ergänzt -> insgesamt {len(existing)} Lebensmittel in {out_path}")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Verwendung: python3 tools/import_bls.py pfad/zur/BLS_4_0.csv [foods.json]")
        sys.exit(1)
    convert_csv(Path(sys.argv[1]), Path(sys.argv[2]) if len(sys.argv) > 2 else Path("foods.json"))
