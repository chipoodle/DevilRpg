#!/usr/bin/env python3
"""Read-only audit of Anvil ``StructureStart`` records for the military settlement worldgen.

Modes
-----
``candidates`` replicates Minecraft 1.21.1's linear ``random_spread`` candidate formula for the
productive military settlement placement (spacing 80, separation 40, salt 14272635) and prints the
console ``forceload`` commands that materialise a 3x3 chunk window around every candidate. Run them
in a disposable dedicated-server world (see docs/autonomous-village/GUARD-SETTLEMENTS-PHASE-1-
WORLDGEN-2026-12-28.md section 12) and then run ``audit`` on that world.

``audit`` scans every ``region/r.*.mca`` under the given world/GameDir roots, reads the world seed
from ``level.dat``, de-duplicates identical starts that appear in copies of the same world, uses the
union of all piece bounding boxes as each structure's box and reports the closest military/vanilla
pairs by 3D gap, plus any actual 3D intersections. It never modifies a world.

Examples
--------
  python tools/worldgen/structure_overlap_audit.py candidates 42 --radius 2
  python tools/worldgen/structure_overlap_audit.py audit build/overlap-lab build/visual-tests/game

The scanner understands the vanilla Anvil format (GZIP/zlib/raw chunks) and NBT types used by
StructureStarts. It does not load Minecraft or NeoForge.
"""
from __future__ import annotations

import argparse
import gzip
import math
import struct
import sys
import zlib
from collections import defaultdict
from pathlib import Path

TARGET = "devilrpg:military_settlement"
SPACING = 80
SEPARATION = 40
SALT = 14272635
MASK48 = (1 << 48) - 1
JAVA_MULT = 0x5DEECE66D
JAVA_ADD = 0xB


# --------------------------------------------------------------------------------------------- #
# Candidate chunk formula (Minecraft 1.21.1 RandomSpreadStructurePlacement, linear spread type)
# --------------------------------------------------------------------------------------------- #
class _JavaRandom:
    """java.util.Random for the two nextInt(bound) draws performed by the linear spread type."""

    def __init__(self, seed: int) -> None:
        self.seed = (seed ^ JAVA_MULT) & MASK48

    def next_bits(self, bits: int) -> int:
        self.seed = (self.seed * JAVA_MULT + JAVA_ADD) & MASK48
        return self.seed >> (48 - bits)

    def next_int(self, bound: int) -> int:
        if bound <= 0:
            raise ValueError("bound must be positive")
        if bound & -bound == bound:
            return (bound * self.next_bits(31)) >> 31
        while True:
            bits = self.next_bits(31)
            value = bits % bound
            if bits - value + (bound - 1) < (1 << 31):
                return value


def _signed64(value: int) -> int:
    value &= (1 << 64) - 1
    return value - (1 << 64) if value >= (1 << 63) else value


def candidate_chunk(seed: int, region_x: int, region_z: int,
                    spacing: int = SPACING, separation: int = SEPARATION,
                    salt: int = SALT) -> tuple[int, int]:
    """Chunk produced by ``getPotentialStructureChunk(seed, regionX*spacing, regionZ*spacing)``."""
    large = _signed64(region_x * 341873128712 + region_z * 132897987541 + seed + salt)
    rng = _JavaRandom(large)
    bound = spacing - separation
    return (region_x * spacing + rng.next_int(bound),
            region_z * spacing + rng.next_int(bound))


# --------------------------------------------------------------------------------------------- #
# NBT / Anvil parsing
# --------------------------------------------------------------------------------------------- #
def _read_string(buf: bytes, pos: int) -> tuple[str, int]:
    (length,) = struct.unpack_from(">H", buf, pos)
    pos += 2
    return bytes(buf[pos:pos + length]).decode("utf-8", "replace"), pos + length


def _read_payload(buf: bytes, pos: int, tag: int):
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
        (length,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return bytes(buf[pos:pos + length]), pos + length
    if tag == 8:
        return _read_string(buf, pos)
    if tag == 9:
        element = buf[pos]
        pos += 1
        (length,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        values = []
        for _ in range(length):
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
        (length,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return list(struct.unpack_from(">" + "i" * length, buf, pos)), pos + 4 * length
    if tag == 12:
        (length,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return list(struct.unpack_from(">" + "q" * length, buf, pos)), pos + 8 * length
    raise ValueError(f"unsupported NBT tag {tag}")


def _parse_root(raw: bytes):
    if raw[0] != 10:
        return None
    _, pos = _read_string(raw, 1)
    root, _ = _read_payload(raw, pos, 10)
    return root


def read_seed(world: Path):
    level = world / "level.dat"
    if not level.is_file():
        return None
    try:
        root = _parse_root(gzip.decompress(level.read_bytes()))
    except Exception:
        return None
    data = root.get("Data", {}) if isinstance(root, dict) else {}
    settings = data.get("WorldGenSettings")
    if isinstance(settings, dict):
        return settings.get("seed")
    return data.get("Seed")


def scan_region(path: Path, region_x: int, region_z: int):
    data = path.read_bytes()
    if len(data) < 8192:
        return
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
        structures = root.get("structures") or root.get("Structures")
        if not isinstance(structures, dict):
            continue
        starts = structures.get("starts") or structures.get("Starts")
        if not isinstance(starts, dict):
            continue
        for structure_id, start in starts.items():
            if not isinstance(start, dict):
                continue
            chunk_x = start.get("ChunkX", region_x * 32 + (index & 31))
            chunk_z = start.get("ChunkZ", region_x * 32 + (index >> 5))
            box = None
            pieces = 0
            template = ""
            for child in start.get("Children", []) or []:
                if not isinstance(child, dict) or "BB" not in child:
                    continue
                raw_box = child["BB"]
                if not (isinstance(raw_box, list) and len(raw_box) >= 6):
                    continue
                pieces += 1
                if not template:
                    location_id = child.get("Template", "")
                    if not location_id and isinstance(child.get("pool_element"), dict):
                        location_id = child["pool_element"].get("location", "")
                    template = f"{location_id}|{child.get('rotation', '')}"
                current = [int(v) for v in raw_box[:6]]
                box = current if box is None else [
                    min(box[0], current[0]), min(box[1], current[1]), min(box[2], current[2]),
                    max(box[3], current[3]), max(box[4], current[4]), max(box[5], current[5])]
            yield str(structure_id), int(chunk_x), int(chunk_z), box, pieces, template


def world_dirs(roots):
    seen = set()
    for root in map(Path, roots):
        if not root.exists():
            continue
        candidates = [root]
        games = [root]
        for child in root.iterdir():
            if child.is_dir() and ((child / "saves").is_dir() or (child / "world" / "region").is_dir()):
                games.append(child)
        for game in games:
            saves = game / "saves"
            if saves.is_dir():
                candidates.extend(p for p in saves.iterdir() if p.is_dir())
            dedicated_world = game / "world"  # dedicated server default level-name in the sampling lab
            if (dedicated_world / "region").is_dir():
                candidates.append(dedicated_world)
        for candidate in candidates:
            region = candidate / "region"
            if region.is_dir() and any(region.glob("r.*.mca")):
                key = str(candidate.resolve()).lower()
                if key not in seen:
                    seen.add(key)
                    yield candidate


def scan_world(world: Path):
    starts = []
    for mca in sorted((world / "region").glob("r.*.mca")):
        parts = mca.stem.split(".")
        region_x, region_z = int(parts[1]), int(parts[2])
        starts.extend(scan_region(mca, region_x, region_z))
    return starts


# --------------------------------------------------------------------------------------------- #
# Gap computation
# --------------------------------------------------------------------------------------------- #
def _axis_gap(a_min, a_max, b_min, b_max):
    return max(a_min - b_max, b_min - a_max, 0)


def gaps(military_box, other_box):
    dx = _axis_gap(military_box[0], military_box[3], other_box[0], other_box[3])
    dy = _axis_gap(military_box[1], military_box[4], other_box[1], other_box[4])
    dz = _axis_gap(military_box[2], military_box[5], other_box[2], other_box[5])
    return math.sqrt(dx * dx + dy * dy + dz * dz), math.hypot(dx, dz)


def collect_unique(roots):
    """Return (starts_by_seed, worlds_by_seed, skipped_worlds) de-duplicated by seed/structure/chunk."""
    seed_cache: dict[str, object] = {}
    unique: dict[tuple, tuple] = {}
    worlds_by_seed = defaultdict(set)
    skipped = []
    for world in world_dirs(roots):
        key = str(world).lower()
        if key not in seed_cache:
            seed_cache[key] = read_seed(world)
        seed = seed_cache[key]
        if seed is None:
            skipped.append(str(world))
            continue
        worlds_by_seed[seed].add(str(world))
        for sid, cx, cz, box, pieces, template in scan_world(world):
            unique.setdefault((seed, sid, cx, cz), (str(world), box, pieces, template))
    starts_by_seed = defaultdict(list)
    for (seed, sid, cx, cz), (world, box, pieces, template) in unique.items():
        starts_by_seed[seed].append((sid, cx, cz, box, pieces, template, world))
    return starts_by_seed, worlds_by_seed, skipped


def audit(roots, coverage_radius: int | None, max_report: int):
    starts_by_seed, worlds_by_seed, skipped = collect_unique(roots)
    print(f"unique_seeds={len(starts_by_seed)} skipped_worlds_without_seed={len(skipped)}")
    total_military = 0
    total_vanilla = 0
    all_pairs = []
    for seed in sorted(starts_by_seed, key=lambda value: (value is None, value)):
        starts = sorted(starts_by_seed[seed], key=lambda s: (s[0], s[1], s[2]))
        military = [s for s in starts if s[0] == TARGET]
        vanilla = [s for s in starts if s[0] != TARGET and s[3] is not None]
        total_military += len(military)
        total_vanilla += len(vanilla)
        types = defaultdict(int)
        for s in starts:
            types[s[0]] += 1
        print(f"SEED {seed} worlds={len(worlds_by_seed[seed])} military={len(military)} "
              f"vanilla_with_box={len(vanilla)}")
        for ms in military:
            print(f"  MIL chunk=({ms[1]},{ms[2]}) bb={ms[3]} template={ms[5]}")
        print("  TYPES " + ", ".join(f"{k}={v}" for k, v in sorted(types.items())))
        for ms in military:
            pairs = []
            for vs in vanilla:
                chunk_distance = max(abs(ms[1] - vs[1]), abs(ms[2] - vs[2]))
                if coverage_radius is not None and chunk_distance > coverage_radius:
                    continue
                distance_3d, distance_horizontal = gaps(ms[3], vs[3])
                pairs.append((distance_3d, distance_horizontal, vs[0], vs[1], vs[2], vs[3]))
            pairs.sort()
            for distance_3d, distance_horizontal, sid, vcx, vcz, vbox in pairs[:3]:
                all_pairs.append((seed, ms[1], ms[2], sid, distance_3d, distance_horizontal,
                                  max(abs(ms[1] - vcx), abs(ms[2] - vcz))))
                print(f"    NEAREST {sid} chunk=({vcx},{vcz}) gap3d={distance_3d:.1f} "
                      f"gapHoriz={distance_horizontal:.1f} chunkDistance={max(abs(ms[1] - vcx), abs(ms[2] - vcz))} "
                      f"bb={vbox}")
        if not military:
            print(f"  NO_MILITARY_STARTS seed={seed}")
    all_pairs.sort(key=lambda pair: pair[4])
    print(f"TOTAL unique_military={total_military} unique_vanilla_with_box={total_vanilla}")
    print(f"CLOSEST_{min(max_report, len(all_pairs))}")
    for pair in all_pairs[:max_report]:
        seed, mcx, mcz, sid, d3, dh, _cd = pair
        print(f"  seed={seed} mil=({mcx},{mcz}) {sid} gap3d={d3:.1f} gapHoriz={dh:.1f}")
    print(f"INTERSECTIONS_3D={sum(1 for p in all_pairs if p[4] <= 0.0)}")
    print(f"PAIRS_WITHIN_16_BLOCKS_3D={sum(1 for p in all_pairs if p[4] < 16)}")
    if coverage_radius is not None:
        print(f"COVERAGE_FILTER chunk_radius<={coverage_radius} (max |dChunkX|, |dChunkZ|)")


def command_candidates(seed: int, radius: int):
    print(f"# seed={seed} regions=[-{radius}..{radius}]^2 "
          f"({(2 * radius + 1) ** 2} random_spread candidates, spacing={SPACING}, "
          f"separation={SEPARATION}, salt={SALT})")
    print("# Run in a disposable dedicated-server console, then: save-all flush / stop")
    for region_x in range(-radius, radius + 1):
        for region_z in range(-radius, radius + 1):
            cx, cz = candidate_chunk(seed, region_x, region_z)
            print(f"# region=({region_x},{region_z}) candidate_chunk=({cx},{cz})")
            print(f"forceload add {(cx - 1) * 16} {(cz - 1) * 16} {(cx + 1) * 16} {(cz + 1) * 16}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="mode", required=True)
    cand = sub.add_parser("candidates", help="print forceload commands for one seed")
    cand.add_argument("seed", type=int)
    cand.add_argument("--radius", type=int, default=3)
    aud = sub.add_parser("audit", help="scan worlds and report 3D military/vanilla gaps")
    aud.add_argument("paths", nargs="+")
    aud.add_argument("--coverage-radius", type=int, default=None,
                     help="only compare vanilla starts within this Chebyshev chunk distance")
    aud.add_argument("--closest", type=int, default=15)
    args = parser.parse_args()
    if args.mode == "candidates":
        command_candidates(args.seed, args.radius)
    else:
        audit(args.paths, args.coverage_radius, args.closest)


if __name__ == "__main__":
    main()
