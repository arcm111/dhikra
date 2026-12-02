#!/usr/bin/env python3
"""
Packs Natural Earth's outlines (public domain, naturalearthdata.com) into the qibla compass's world
map, app/src/main/assets/world_map.bin:

    python3 -I scripts/worldmap/build_world_map.py ne_110m_land.geojson \
        ne_110m_admin_0_boundary_lines_land.geojson ne_50m_admin_0_countries.geojson

Format (big-endian): b"DWM1", int32 ring count, then each ring: byte kind (0 land outline, closed and
filled; 1 border line; 2 Saudi Arabia's outline, closed, highlighted — from the finer 50m countries),
int32 point count, the points as int16 latitude and longitude in hundredths of a degree (about a
kilometre).
"""
import json
import struct
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parents[2] / "app/src/main/assets/world_map.bin"


def rings(geometry):
    kind = geometry["type"]
    coords = geometry["coordinates"]
    if kind == "Polygon":
        return coords
    if kind == "MultiPolygon":
        return [ring for polygon in coords for ring in polygon]
    if kind == "LineString":
        return [coords]
    if kind == "MultiLineString":
        return coords
    sys.exit(f"unexpected geometry: {kind}")


def read(path, kind, country=None):
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    out = []
    for feature in data["features"]:
        if country and feature["properties"].get("ADM0_A3") != country:
            continue
        for ring in rings(feature["geometry"]):
            points = [(round(lat * 100), round(lon * 100)) for lon, lat, *_ in ring]
            # Consecutive repeats (after rounding) dropped.
            points = [p for i, p in enumerate(points) if i == 0 or p != points[i - 1]]
            if len(points) >= 2:
                out.append((kind, points))
    return out


def main():
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    all_rings = read(sys.argv[1], 0) + read(sys.argv[2], 1) + read(sys.argv[3], 2, country="SAU")
    if not any(k == 2 for k, _ in all_rings):
        sys.exit("Saudi Arabia (SAU) not found in the countries file")
    blob = bytearray(b"DWM1")
    blob += struct.pack(">i", len(all_rings))
    for kind, points in all_rings:
        blob += struct.pack(">bi", kind, len(points))
        for lat, lon in points:
            blob += struct.pack(">hh", lat, lon)
    OUT.write_bytes(bytes(blob))
    land = sum(1 for k, _ in all_rings if k == 0)
    saudi = sum(1 for k, _ in all_rings if k == 2)
    print(f"Wrote {OUT.relative_to(OUT.parents[4])}: {land} land rings, {len(all_rings) - land - saudi} border lines, "
          f"{saudi} Saudi Arabia rings, "
          f"{sum(len(p) for _, p in all_rings)} points, {len(blob)} bytes")


if __name__ == "__main__":
    main()
