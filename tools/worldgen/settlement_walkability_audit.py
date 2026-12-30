#!/usr/bin/env python3
"""Read-only walkability / circulation audit of a placed structure volume in an Anvil world.

The audit decodes block states inside a bounding box (palette + packed long arrays), builds a
ground-level height map in a small Y band, treats closed wooden doors / fence gates as openable
(for a player walking through and opening them), and flood-fills walkable columns (one-block step
up/down allowed). It reports which named target columns are reachable from the start cell.

This is a diagnostic for the military settlement Fase 1 review; it does not load Minecraft and never
modifies the world. Example (natural seed-42 core_dark_oak settlement in the review template):

  python tools/worldgen/settlement_walkability_audit.py <WorldDir> \
      --bbox 2914 71 -3694 2934 82 -3672 --start 2923,-3673 \
      --target courtyard_north=2924,-3688 --target courtyard_south=2924,-3679 \
      --target building_left=2918,-3684 --target building_right=2930,-3684
"""
from __future__ import annotations

import argparse
import gzip
import math
import struct
import zlib
from collections import deque
from pathlib import Path

PASSABLE = {
    "minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:short_grass",
    "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern", "minecraft:dead_bush",
    "minecraft:poppy", "minecraft:dandelion", "minecraft:blue_orchid", "minecraft:torch",
    "minecraft:wall_torch", "minecraft:soul_torch", "minecraft:snow", "minecraft:vine",
    "minecraft:glow_lichen", "minecraft:redstone_wire", "minecraft:rail", "minecraft:lever",
    "minecraft:redstone_torch", "minecraft:wall_redstone_torch",
}


def _read_string(buf, pos):
    (length,) = struct.unpack_from(">H", buf, pos)
    pos += 2
    return bytes(buf[pos:pos + length]).decode("utf-8", "replace"), pos + length


def _read_payload(buf, pos, tag):
    if tag == 1:
        return struct.unpack_from(">b", buf, pos)[0], pos + 1
    if tag == 2:
        return struct.unpack_from(">h", buf, pos)[0], pos + 2
    if tag == 3:
        return struct.unpack_from(">i", buf, pos)[0], pos + 4
    if tag == 4:
        return struct.unpack_from(">q", buf, pos)[0], pos + 8
    if tag == 5:
        return struct.unpack_from(">f", buf, pos)[0], pos + 4
    if tag == 6:
        return struct.unpack_from(">d", buf, pos)[0], pos + 8
    if tag == 7:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return bytes(buf[pos:pos + n]), pos + n
    if tag == 8:
        return _read_string(buf, pos)
    if tag == 9:
        element = buf[pos]
        pos += 1
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        values = []
        for _ in range(n):
            value, pos = _read_payload(buf, pos, element)
            values.append(value)
        return values, pos
    if tag == 10:
        values = {}
        while True:
            child = buf[pos]
            pos += 1
            if child == 0:
                return values, pos
            name, pos = _read_string(buf, pos)
            value, pos = _read_payload(buf, pos, child)
            values[name] = value
    if tag == 11:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return list(struct.unpack_from(">" + "i" * n, buf, pos)), pos + 4 * n
    if tag == 12:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return list(struct.unpack_from(">" + "q" * n, buf, pos)), pos + 8 * n
    raise ValueError(f"unsupported NBT tag {tag}")


def _parse_root(raw):
    if raw[0] != 10:
        return None
    _, pos = _read_string(raw, 1)
    root, _ = _read_payload(raw, pos, 10)
    return root


def load_chunks(world: Path, region_xs, region_zs):
    chunks = {}
    for rx in region_xs:
        for rz in region_zs:
            path = world / "region" / f"r.{rx}.{rz}.mca"
            if not path.exists():
                continue
            data = path.read_bytes()
            if len(data) < 8192:
                continue
            for index in range(1024):
                location = struct.unpack_from(">I", data, index * 4)[0]
                offset, count = location >> 8, location & 255
                if offset < 2 or count == 0:
                    continue
                start = offset * 4096
                if start + 5 > len(data):
                    continue
                (length,) = struct.unpack_from(">I", data, start)
                if length < 1 or start + 4 + length > len(data):
                    continue
                compression = data[start + 4]
                payload = data[start + 5:start + 4 + length]
                try:
                    if compression == 1:
                        raw = gzip.decompress(payload)
                    elif compression == 2:
                        raw = zlib.decompress(payload)
                    elif compression == 3:
                        raw = payload
                    else:
                        continue
                    root = _parse_root(raw)
                except Exception:
                    continue
                if not isinstance(root, dict):
                    continue
                cx = root.get("xPos", rx * 32 + (index & 31))
                cz = root.get("zPos", rz * 32 + (index >> 5))
                chunks[(cx, cz)] = root
    return chunks


def block_at(chunks, x, y, z):
    root = chunks.get((x >> 4, z >> 4))
    if root is None:
        return "minecraft:void_air"
    for section in root.get("sections", []) or []:
        if section.get("Y") != (y >> 4):
            continue
        states = section.get("block_states", {})
        palette = states.get("palette", [])
        n = len(palette)
        if n == 0:
            return "minecraft:air"
        if n == 1:
            return palette[0].get("Name", "minecraft:air")
        bits = max(4, (n - 1).bit_length())
        data = states.get("data", [])
        index = (y & 15) * 256 + (z & 15) * 16 + (x & 15)
        entries_per_long = 64 // bits
        long_index = index // entries_per_long
        offset = (index % entries_per_long) * bits
        if long_index >= len(data):
            return "minecraft:air"
        packed = data[long_index] & ((1 << 64) - 1)
        palette_index = (packed >> offset) & ((1 << bits) - 1)
        if palette_index >= n:
            return "minecraft:air"
        return palette[palette_index].get("Name", "minecraft:air")
    return "minecraft:void_air"


def passable(name, open_doors=True):
    if name in PASSABLE:
        return True
    return open_doors and ("_door" in name or "_fence_gate" in name or "trapdoor" in name)


def floor_of(chunks, x, z, y_min, y_max, open_doors=True):
    """Lowest non-passable block in the ground band with two passable cells above it."""
    for y in range(y_min, y_max + 1):
        block = block_at(chunks, x, y, z)
        if passable(block, open_doors):
            continue
        if (passable(block_at(chunks, x, y + 1, z), open_doors)
                and passable(block_at(chunks, x, y + 2, z), open_doors)):
            return y
    return None


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("world", help="world directory that contains region/ (not a GameDir)")
    parser.add_argument("--bbox", nargs=6, type=int, required=True,
                        metavar=("X1", "Y1", "Z1", "X2", "Y2", "Z2"))
    parser.add_argument("--start", required=True, help="x,z of the start cell (inside gate)")
    parser.add_argument("--target", action="append", default=[],
                        help="name=x,z target cell (repeatable)")
    parser.add_argument("--floor-min", type=int, default=68,
                        help="lowest Y of the ground-floor band (default 68)")
    parser.add_argument("--floor-max", type=int, default=74,
                        help="highest Y of the ground-floor band (default 74)")
    parser.add_argument("--no-open-doors", action="store_true",
                        help="treat closed doors/fence gates as solid")
    args = parser.parse_args()
    open_doors = not args.no_open_doors
    world = Path(args.world)
    x1, _y1, z1, x2, _y2, z2 = args.bbox
    region_xs = sorted({x >> 9 for x in (x1, x2)} | {x >> 9 for x in range(x1, x2 + 1, 16)})
    region_zs = sorted({z >> 9 for z in (z1, z2)} | {z >> 9 for z in range(z1, z2 + 1, 16)})
    chunks = load_chunks(world, region_xs, region_zs)
    print("chunks_loaded=", len(chunks))

    floors = {}
    for z in range(z1, z2 + 1):
        for x in range(x1, x2 + 1):
            y = floor_of(chunks, x, z, args.floor_min, args.floor_max, open_doors)
            if y is not None:
                floors[(x, z)] = y
    print("walkable_columns=", len(floors))
    sx, sz = (int(v) for v in args.start.split(","))
    if (sx, sz) not in floors:
        raise SystemExit(f"start cell ({sx},{sz}) is not walkable in the ground band")
    seen = {(sx, sz)}
    queue = deque([(sx, sz)])
    while queue:
        x, z = queue.popleft()
        fy = floors[(x, z)]
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if (nx, nz) in seen or (nx, nz) not in floors:
                continue
            if abs(floors[(nx, nz)] - fy) > 1:
                continue
            seen.add((nx, nz))
            queue.append((nx, nz))
    print(f"start=({sx},{sz}) reached={len(seen)}/{len(floors)} open_doors={open_doors}")
    for spec in args.target:
        name, coords = spec.split("=", 1)
        tx, tz = (int(v) for v in coords.split(","))
        print(f"target {name} ({tx},{tz}) walkable={(tx, tz) in floors} reachable={(tx, tz) in seen} "
              f"floor={floors.get((tx, tz))}")
    unreachable = sorted(p for p in floors if p not in seen)
    print("unreachable_count=", len(unreachable))
    print("unreachable_sample=", unreachable[:30])
    print("map (# reached, o walkable-unreachable, . none):")
    for z in range(z1, z2 + 1):
        print(f"z={z} " + "".join("#" if (x, z) in seen else ("o" if (x, z) in floors else ".")
                               for x in range(x1, x2 + 1)))


if __name__ == "__main__":
    main()
