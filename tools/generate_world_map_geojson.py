#!/usr/bin/env python3
"""Convert Simplemaps SVG paths into a GeoJSON feature collection."""

from __future__ import annotations

import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from collections import OrderedDict
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Tuple

COMMAND_PATTERN = re.compile(r"[-+]?\d*\.?\d+(?:[eE][-+]?\d+)?")
COMMANDS = set("MmLlHhVvZz")

Point = Tuple[float, float]
Ring = List[Point]


def parse_path_data(path_data: str) -> List[Ring]:
    """Parse a limited subset of SVG path commands into absolute rings."""
    tokens: List[object] = []
    index = 0
    data_length = len(path_data)

    while index < data_length:
        char = path_data[index]
        if char in COMMANDS:
            tokens.append(char)
            index += 1
            continue
        if char in {" ", "\t", "\n", "\r", ","}:
            index += 1
            continue
        match = COMMAND_PATTERN.match(path_data, index)
        if not match:
            raise ValueError(f"Unsupported path data near: {path_data[index:index+20]}")
        tokens.append(float(match.group()))
        index = match.end()

    rings: List[Ring] = []
    current_ring: Ring = []
    current_point: Point = (0.0, 0.0)
    start_point: Optional[Point] = None
    command: Optional[str] = None

    def points_close(a: Point, b: Point, eps: float = 1e-6) -> bool:
        return abs(a[0] - b[0]) <= eps and abs(a[1] - b[1]) <= eps

    def finalize_ring() -> None:
        nonlocal current_ring, start_point, current_point
        if current_ring:
            target = start_point if start_point is not None else current_ring[0]
            if not points_close(current_ring[-1], target):
                current_ring.append(target)
            if len(current_ring) >= 4:
                rings.append(list(current_ring))
            current_point = target
        current_ring = []
        start_point = None

    i = 0
    while i < len(tokens):
        token = tokens[i]
        if isinstance(token, str):
            command = token
            i += 1
            if command in {"Z", "z"}:
                finalize_ring()
            continue

        if command is None:
            raise ValueError("Path data contains coordinates without an initial command.")

        if command in {"M", "m"}:
            if i + 1 >= len(tokens) or isinstance(tokens[i + 1], str):
                raise ValueError("Move command requires coordinate pairs.")
            x = float(token)
            y = float(tokens[i + 1])
            i += 2
            if command == "M":
                new_point = (x, y)
            else:
                new_point = (current_point[0] + x, current_point[1] + y)
            finalize_ring()
            current_ring = [new_point]
            start_point = new_point
            current_point = new_point
            command = "L" if command == "M" else "l"
            continue

        if command in {"L", "l"}:
            if i + 1 >= len(tokens) or isinstance(tokens[i + 1], str):
                raise ValueError("Line command requires coordinate pairs.")
            x = float(token)
            y = float(tokens[i + 1])
            i += 2
            if command == "L":
                new_point = (x, y)
            else:
                new_point = (current_point[0] + x, current_point[1] + y)
            current_point = new_point
            if not current_ring:
                current_ring = [new_point]
                start_point = new_point
            else:
                current_ring.append(new_point)
            continue

        if command in {"H", "h"}:
            x = float(token)
            i += 1
            if command == "H":
                new_point = (x, current_point[1])
            else:
                new_point = (current_point[0] + x, current_point[1])
            current_point = new_point
            if not current_ring:
                current_ring = [new_point]
                start_point = new_point
            else:
                current_ring.append(new_point)
            continue

        if command in {"V", "v"}:
            y = float(token)
            i += 1
            if command == "V":
                new_point = (current_point[0], y)
            else:
                new_point = (current_point[0], current_point[1] + y)
            current_point = new_point
            if not current_ring:
                current_ring = [new_point]
                start_point = new_point
            else:
                current_ring.append(new_point)
            continue

        raise ValueError(f"Unsupported SVG path command: {command}")

    finalize_ring()
    return rings


def load_regions_from_svg(svg_path: str) -> "OrderedDict[str, Dict[str, object]]":
    tree = ET.parse(svg_path)
    root = tree.getroot()

    regions: "OrderedDict[str, Dict[str, object]]" = OrderedDict()

    for element in root.iter():
        if not element.tag.endswith("path"):
            continue
        path_data = element.attrib.get("d")
        if not path_data:
            continue

        raw_id = element.attrib.get("id", "")
        raw_name = element.attrib.get("name", "")
        raw_class = element.attrib.get("class", "")

        key = (raw_id or raw_name or raw_class).strip() or f"path_{len(regions) + 1}"

        region = regions.setdefault(
            key,
            {
                "id": raw_id.strip() or None,
                "name": (raw_name or raw_class or key).strip() or key,
                "class": raw_class.strip() or None,
                "polygons": [],
            },
        )

        try:
            rings = parse_path_data(path_data)
        except ValueError as exc:  # pragma: no cover - developer feedback
            raise ValueError(f"Failed to parse path for region '{key}': {exc}") from exc

        if not rings:
            continue

        if raw_name.strip():
            region["name"] = raw_name.strip()
        if raw_id.strip():
            region["id"] = raw_id.strip()
        if raw_class.strip():
            region["class"] = raw_class.strip()

        region["polygons"].extend(rings)

    return regions


def convert_regions_to_geojson(regions: "OrderedDict[str, Dict[str, object]]", precision: int) -> Dict[str, object]:
    features: List[Dict[str, object]] = []

    def round_point(point: Point) -> List[float]:
        return [round(point[0], precision), round(point[1], precision)]

    for key, region in regions.items():
        polygons: List[Ring] = region["polygons"]
        if not polygons:
            continue

        polygon_coords: List[List[List[float]]] = []
        for ring in polygons:
            if len(ring) < 4:
                continue
            polygon_coords.append([round_point(point) for point in ring])

        if not polygon_coords:
            continue

        if len(polygon_coords) == 1:
            geometry = {"type": "Polygon", "coordinates": polygon_coords}
        else:
            geometry = {"type": "MultiPolygon", "coordinates": [[coords] for coords in polygon_coords]}

        region_id = region.get("id") or region.get("class") or key
        name = region.get("name") or region_id

        properties: Dict[str, object] = {"name": name, "id": region_id}
        region_class = region.get("class")
        if region_class and region_class != region_id:
            properties["class"] = region_class

        features.append(
            {
                "type": "Feature",
                "id": region_id,
                "properties": properties,
                "geometry": geometry,
            }
        )

    features.sort(key=lambda feature: str(feature["properties"].get("name", "")))

    return {"type": "FeatureCollection", "features": features}


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--svg",
        required=True,
        help="Path to the Simplemaps SVG file.",
    )
    parser.add_argument(
        "--output",
        required=True,
        help="Destination GeoJSON file path.",
    )
    parser.add_argument(
        "--precision",
        type=int,
        default=4,
        help="Decimal precision used when rounding coordinates.",
    )
    args = parser.parse_args(argv)

    regions = load_regions_from_svg(args.svg)
    if not regions:
        raise SystemExit("No path data found in SVG file.")

    geojson = convert_regions_to_geojson(regions, args.precision)

    output_path = Path(args.output)
    if output_path.parent != Path():
        output_path.parent.mkdir(parents=True, exist_ok=True)

    with output_path.open("w", encoding="utf-8") as fh:
        json.dump(geojson, fh, ensure_ascii=False, indent=2)
        fh.write("\n")

    return 0


if __name__ == "__main__":  # pragma: no cover - script entrypoint
    sys.exit(main())
