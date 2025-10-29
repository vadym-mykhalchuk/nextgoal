#!/usr/bin/env python3
"""Convert Ukraine regions TopoJSON into SVG path commands JSON."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
from typing import Dict, Iterable, List, Sequence, Tuple

Coordinate = Tuple[float, float]


REGION_ID_ALIASES: Dict[str, str] = {
    "cherkasy": "CHERKASY",
    "cherkasy oblast": "CHERKASY",
    "ua.ck": "CHERKASY",
    "chernihiv": "CHERNIHIV",
    "chernihiv oblast": "CHERNIHIV",
    "ua.ch": "CHERNIHIV",
    "chernivtsi": "CHERNIVTSI",
    "chernivtsi oblast": "CHERNIVTSI",
    "ua.cv": "CHERNIVTSI",
    "autonomous republic of crimea": "CRIMEA",
    "crimea": "CRIMEA",
    "ua.43": "CRIMEA",
    "dnipropetrovsk": "DNIPROPETROVSK",
    "dnipropetrovsk oblast": "DNIPROPETROVSK",
    "ua.dp": "DNIPROPETROVSK",
    "donetsk": "DONETSK",
    "donetsk oblast": "DONETSK",
    "ua.do": "DONETSK",
    "ivano-frankivsk": "IVANO_FRANKIVSK",
    "ivano frankivsk": "IVANO_FRANKIVSK",
    "ivano-frankivsk oblast": "IVANO_FRANKIVSK",
    "ivano frankivsk oblast": "IVANO_FRANKIVSK",
    "ua.if": "IVANO_FRANKIVSK",
    "kharkiv": "KHARKIV",
    "kharkiv oblast": "KHARKIV",
    "ua.kh": "KHARKIV",
    "kherson": "KHERSON",
    "kherson oblast": "KHERSON",
    "ua.ks": "KHERSON",
    "khmelnytskyi": "KHMELNYTSKYI",
    "khmelnytskyy": "KHMELNYTSKYI",
    "khmelnytskyi oblast": "KHMELNYTSKYI",
    "ua.km": "KHMELNYTSKYI",
    "kirovohrad": "KIROVOHRAD",
    "kirovohrad oblast": "KIROVOHRAD",
    "ua.kr": "KIROVOHRAD",
    "kyiv city": "KYIV_CITY",
    "kyiv": "KYIV_OBLAST",
    "kyiv oblast": "KYIV_OBLAST",
    "ua.ki": "KYIV_OBLAST",
    "ua.ky": "KYIV_CITY",
    "luhansk": "LUHANSK",
    "luhansk oblast": "LUHANSK",
    "ua.lg": "LUHANSK",
    "lviv": "LVIV",
    "lviv oblast": "LVIV",
    "ua.lv": "LVIV",
    "mykolaiv": "MYKOLAIV",
    "mykolaiv oblast": "MYKOLAIV",
    "ua.my": "MYKOLAIV",
    "odesa": "ODESA",
    "odesa oblast": "ODESA",
    "ua.od": "ODESA",
    "poltava": "POLTAVA",
    "poltava oblast": "POLTAVA",
    "ua.pl": "POLTAVA",
    "rivne": "RIVNE",
    "rivne oblast": "RIVNE",
    "ua.rv": "RIVNE",
    "sumy": "SUMY",
    "sumy oblast": "SUMY",
    "ua.sm": "SUMY",
    "ternopil": "TERNOPIL",
    "ternopil oblast": "TERNOPIL",
    "ua.te": "TERNOPIL",
    "vinnytsia": "VINNYTSIA",
    "vinnytsya": "VINNYTSIA",
    "vinnytsia oblast": "VINNYTSIA",
    "ua.vi": "VINNYTSIA",
    "volyn": "VOLYN",
    "volyn oblast": "VOLYN",
    "ua.vo": "VOLYN",
    "zakarpattia": "ZAKARPATTIA",
    "zakarpattia oblast": "ZAKARPATTIA",
    "transcarpathia oblast": "ZAKARPATTIA",
    "transcarpathia": "ZAKARPATTIA",
    "ua.zk": "ZAKARPATTIA",
    "zaporizhzhia": "ZAPORIZHZHIA",
    "zaporizhzhia oblast": "ZAPORIZHZHIA",
    "zaporizhia": "ZAPORIZHZHIA",
    "ua.za": "ZAPORIZHZHIA",
    "zhytomyr": "ZHYTOMYR",
    "zhytomyr oblast": "ZHYTOMYR",
    "ua.zh": "ZHYTOMYR",
}

TARGET_WIDTH = 1000.0


def decode_arcs(arcs: Sequence[Sequence[Sequence[int]]], transform: Dict[str, Sequence[float]] | None) -> List[List[Coordinate]]:
    scale_x = scale_y = 1.0
    translate_x = translate_y = 0.0
    if transform:
        scale_x, scale_y = transform.get("scale", [1.0, 1.0])
        translate_x, translate_y = transform.get("translate", [0.0, 0.0])

    decoded: List[List[Coordinate]] = []
    for arc in arcs:
        x = 0.0
        y = 0.0
        coords: List[Coordinate] = []
        for point in arc:
            if transform:
                dx, dy = point
                x += dx
                y += dy
            else:
                x, y = point
            coords.append((x * scale_x + translate_x, y * scale_y + translate_y))
        decoded.append(coords)
    return decoded


def resolve_arc(arc_index: int, decoded_arcs: Sequence[List[Coordinate]]) -> List[Coordinate]:
    if arc_index >= 0:
        return decoded_arcs[arc_index]
    coords = decoded_arcs[~arc_index][::-1]
    return coords


def normalise_key(value: str | None) -> str | None:
    if value is None:
        return None
    normalised = value.strip().lower()
    for ch in ("'", "’", ".", ",",):
        normalised = normalised.replace(ch, "")
    normalised = normalised.replace("-", " ").replace("_", " ")
    return normalised


def match_region_id(properties: Dict[str, str | None]) -> str:
    for key in ("id", "ID", "NAME_1", "HASC_1", "name", "name_1"):
        value = properties.get(key)
        region = REGION_ID_ALIASES.get(normalise_key(value)) if value is not None else None
        if region:
            return region
    for value in properties.values():
        region = REGION_ID_ALIASES.get(normalise_key(str(value)))
        if region:
            return region
    raise ValueError(f"Unable to resolve region id for properties={properties!r}")


def resolve_ring(ring_definition: Sequence[int] | Sequence[Sequence[int]], decoded_arcs: Sequence[List[Coordinate]]) -> List[Coordinate]:
    if not ring_definition:
        return []
    combined: List[Coordinate] = []
    if isinstance(ring_definition[0], int):  # type: ignore[index]
        arc_sequence = ring_definition  # type: ignore[assignment]
        coords = _merge_arcs(arc_sequence, decoded_arcs)
        if coords and coords[0] != coords[-1]:
            coords.append(coords[0])
        return coords
    for arc_sequence in ring_definition:  # type: ignore[assignment]
        coords = _merge_arcs(arc_sequence, decoded_arcs)
        if not coords:
            continue
        if combined and combined[-1] == coords[0]:
            combined.extend(coords[1:])
        else:
            combined.extend(coords)
    if combined and combined[0] != combined[-1]:
        combined.append(combined[0])
    return combined


def _merge_arcs(arc_sequence: Sequence[int], decoded_arcs: Sequence[List[Coordinate]]) -> List[Coordinate]:
    merged: List[Coordinate] = []
    for arc_index in arc_sequence:
        coords = resolve_arc(arc_index, decoded_arcs)
        if not coords:
            continue
        if merged and merged[-1] == coords[0]:
            merged.extend(coords[1:])
        else:
            merged.extend(coords)
    return merged


def collect_geometry_coords(geometry: Dict, decoded_arcs: Sequence[List[Coordinate]]) -> List[List[List[Coordinate]]]:
    geom_type = geometry["type"]
    geom_arcs = geometry.get("arcs")
    if geom_type == "Polygon":
        return [[resolve_ring(ring, decoded_arcs) for ring in geom_arcs]]
    if geom_type == "MultiPolygon":
        polygons: List[List[List[Coordinate]]] = []
        for polygon in geom_arcs:
            polygons.append([resolve_ring(ring, decoded_arcs) for ring in polygon])
        return polygons
    raise ValueError(f"Unsupported geometry type: {geom_type}")


def compute_bounds(polygons: Iterable[Iterable[Iterable[Coordinate]]]) -> Tuple[float, float, float, float]:
    min_x = min_y = float("inf")
    max_x = max_y = float("-inf")
    for polygon in polygons:
        for ring in polygon:
            for x, y in ring:
                min_x = min(min_x, x)
                min_y = min(min_y, y)
                max_x = max(max_x, x)
                max_y = max(max_y, y)
    return min_x, min_y, max_x, max_y


def transform_coords(polygons: List[List[List[Coordinate]]], scale: float, offset_x: float, offset_y: float, invert_y: bool) -> List[List[List[Coordinate]]]:
    transformed: List[List[List[Coordinate]]] = []
    for polygon in polygons:
        transformed_polygon: List[List[Coordinate]] = []
        for ring in polygon:
            transformed_ring: List[Coordinate] = []
            for x, y in ring:
                tx = (x - offset_x) * scale
                ty = (y - offset_y) * scale
                if invert_y:
                    ty = -ty
                transformed_ring.append((tx, ty))
            transformed_polygon.append(transformed_ring)
        transformed.append(transformed_polygon)
    return transformed


def rings_to_path(rings: List[List[Coordinate]]) -> str:
    segments: List[str] = []
    for ring in rings:
        if not ring:
            continue
        segments.append(f"M{ring[0][0]:.2f},{ring[0][1]:.2f}")
        segments.extend(f"L{x:.2f},{y:.2f}" for x, y in ring[1:])
        segments.append("Z")
    return " ".join(segments)


def build_paths(polygons: List[List[List[Coordinate]]]) -> List[str]:
    return [rings_to_path(rings) for rings in polygons if any(rings)]


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("topojson", type=Path, help="Input TopoJSON file")
    parser.add_argument("output", type=Path, help="Output JSON file path")
    parser.add_argument("--width", type=float, default=TARGET_WIDTH, help="Target width in pixels")
    args = parser.parse_args()

    topo = json.loads(args.topojson.read_text())
    transform = topo.get("transform")
    decoded_arcs = decode_arcs(topo["arcs"], transform)

    objects = topo["objects"]
    geometries = objects.get("ukraine_regions") if "ukraine_regions" in objects else next(iter(objects.values()))
    if geometries.get("type") != "GeometryCollection":
        raise ValueError("Unsupported TopoJSON root: expected GeometryCollection")
    features = geometries["geometries"]

    region_polygons: Dict[str, List[List[List[Coordinate]]]] = {}
    for geometry in features:
        properties = geometry.get("properties", {})
        region_id = match_region_id(properties)
        polygons = collect_geometry_coords(geometry, decoded_arcs)
        region_polygons.setdefault(region_id, []).extend(polygons)

    all_polygons = [polygon for polygons in region_polygons.values() for polygon in polygons]
    min_x, min_y, max_x, max_y = compute_bounds(all_polygons)
    width = max_x - min_x
    height = max_y - min_y
    scale = args.width / width if width else 1.0
    scaled_height = height * scale

    invert_y = True
    baseline_y = max_y if invert_y else min_y

    transformed_regions: Dict[str, List[List[List[Coordinate]]]] = {}
    for region_id, polygons in region_polygons.items():
        transformed = transform_coords(polygons, scale, min_x, baseline_y, invert_y)
        transformed_regions[region_id] = transformed

    output_regions = []
    for region_id in sorted(transformed_regions.keys()):
        paths = build_paths(transformed_regions[region_id])
        output_regions.append({"id": region_id, "paths": paths})

    output_data = {
        "regions": output_regions,
        "metadata": {
            "width": args.width,
            "height": scaled_height,
        },
    }
    args.output.write_text(json.dumps(output_data, indent=2) + "\n")


if __name__ == "__main__":
    main()
