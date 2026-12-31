#!/usr/bin/env python3
"""Validate all Android string resources in values-in/ against values/ across app and player modules."""
from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODULES = ["app", "player"]

FMT_RE = re.compile(r"(?<!%)%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z])")


def extract_placeholders(text: str) -> list[tuple[str, str]]:
    cleaned = text.replace("%%", "")
    found = FMT_RE.findall(cleaned)
    return sorted((idx or "?", typ.lower()) for idx, typ in found)


def parse_xml(path: Path, prefix: str) -> tuple[dict[str, str], dict[str, dict[str, str]], list[str]]:
    errors: list[str] = []
    strings: dict[str, str] = {}
    plurals: dict[str, dict[str, str]] = {}
    raw = path.read_text(encoding="utf-8")
    try:
        tree = ET.fromstring(raw)
    except ET.ParseError as exc:
        return strings, plurals, [f"{prefix}/{path.name}: XML parse error: {exc}"]

    for elem in tree:
        name = elem.attrib.get("name", "")
        if elem.tag == "string":
            if elem.attrib.get("translatable") == "false":
                continue
            txt = "".join(elem.itertext())
            strings[name] = txt
            if "'" in txt:
                stripped = txt.strip()
                if not (stripped.startswith('"') and stripped.endswith('"')):
                    if re.search(r"(?<!\\)'", txt):
                        errors.append(f"{prefix}/{path.name}: unescaped apostrophe in string '{name}'")
        elif elem.tag == "plurals":
            items: dict[str, str] = {}
            for item in elem:
                q = item.attrib.get("quantity", "")
                txt = "".join(item.itertext())
                items[q] = txt
                if "'" in txt and re.search(r"(?<!\\)'", txt):
                    errors.append(f"{prefix}/{path.name}: unescaped apostrophe in plural '{name}[{q}]'")
            plurals[name] = items
    return strings, plurals, errors


def main() -> int:
    all_errors: list[str] = []
    total_files = 0
    total_strings = 0
    total_plurals = 0

    for mod in MODULES:
        res = ROOT / mod / "src" / "main" / "res"
        en_dir = res / "values"
        id_dir = res / "values-in"
        en_files = sorted(en_dir.glob("strings*.xml"))
        for en_file in en_files:
            total_files += 1
            id_file = id_dir / en_file.name
            if not id_file.is_file():
                all_errors.append(f"MISSING file: {mod}/values-in/{en_file.name}")
                continue
            en_str, en_pl, e1 = parse_xml(en_file, f"{mod}/values")
            id_str, id_pl, e2 = parse_xml(id_file, f"{mod}/values-in")
            all_errors.extend(e1)
            all_errors.extend(e2)
            total_strings += len(en_str)
            total_plurals += len(en_pl)

            for k, v in en_str.items():
                if k not in id_str:
                    all_errors.append(f"{mod}/{en_file.name}: missing string '{k}'")
                    continue
                iv = id_str[k]
                if not iv.strip() and v.strip():
                    all_errors.append(f"{mod}/{en_file.name}: empty translation for '{k}'")
                if extract_placeholders(v) != extract_placeholders(iv):
                    all_errors.append(
                        f"{mod}/{en_file.name}: placeholder mismatch in '{k}': en={extract_placeholders(v)} vs in={extract_placeholders(iv)}"
                    )
            for k in id_str:
                if k not in en_str:
                    all_errors.append(f"{mod}/{en_file.name}: extra unknown string '{k}'")

            for k, en_items in en_pl.items():
                if k not in id_pl:
                    all_errors.append(f"{mod}/{en_file.name}: missing plural '{k}'")
                    continue
                id_items = id_pl[k]
                if "other" not in id_items:
                    all_errors.append(f"{mod}/{en_file.name}: plural '{k}' missing quantity='other'")
                    continue
                en_ref = en_items.get("other") or next(iter(en_items.values()), "")
                en_fmt = extract_placeholders(en_ref)
                for q, iv in id_items.items():
                    if en_fmt != extract_placeholders(iv):
                        all_errors.append(
                            f"{mod}/{en_file.name}: plural placeholder mismatch in '{k}[{q}]': en={en_fmt} vs in={extract_placeholders(iv)}"
                        )

    print(
        f"Checked {total_files} files | {total_strings} strings | {total_plurals} plurals | {len(all_errors)} errors"
    )
    for err in all_errors[:80]:
        print("  ERROR:", err)
    if len(all_errors) > 80:
        print(f"  ... and {len(all_errors) - 80} more errors")
    return 1 if all_errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
