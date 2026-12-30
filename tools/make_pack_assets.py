#!/usr/bin/env python3
"""Regenerates resource-pack/ (rod textures, sparkle frame, models, item definitions). Standard library only.

The twelve enchant icons are not touched: the Gradle task copies them from gui_64/ into the ZIP.
"""
import json
import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "resource-pack"
NS = OUT / "assets" / "omnessvoidfishing"
ENCHANTS = sorted(p.stem for p in (ROOT / "gui_64").glob("*.png"))

WOOD = [(58, 38, 34), (92, 60, 46), (128, 86, 60)]
GRIP = [(34, 36, 48), (54, 58, 76)]
EMERALD = [(10, 92, 54), (24, 176, 98), (120, 246, 176)]
STEEL = [(88, 96, 112), (150, 160, 178), (214, 222, 234)]
LINE = (206, 214, 224)


def png(path, width, height, pixels):
    raw = b"".join(b"\0" + b"".join(bytes(pixels.get((x, y), (0, 0, 0, 0))) for x in range(width)) for y in range(height))

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def rod(tip, control, line_to=None):
    """A 32x32 rod from the grip (bottom left) to the tip along a quadratic curve."""
    px = {}

    def put(x, y, color):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < 32 and 0 <= y < 32:
            px[(x, y)] = (*color, 255)

    if line_to:
        for i in range(41):
            t = i / 40
            put(tip[0] + (line_to[0] - tip[0]) * t, tip[1] + (line_to[1] - tip[1]) * t, LINE)
    start = (3, 28)
    points = []
    for i in range(121):
        t = i / 120
        points.append((t, (1 - t) ** 2 * start[0] + 2 * t * (1 - t) * control[0] + t * t * tip[0],
                       (1 - t) ** 2 * start[1] + 2 * t * (1 - t) * control[1] + t * t * tip[1]))
    for t, x, y in points:
        ramp = GRIP if t < 0.24 else WOOD
        put(x + 1, y, ramp[0])
        if t < 0.7:
            put(x + 1, y + 1, ramp[0])
        if t < 0.24:
            put(x, y + 1, ramp[0])
    for t, x, y in points:
        put(x, y, (GRIP if t < 0.24 else WOOD)[-1])
        if 0.24 <= t < 0.7:
            put(x, y + 1, WOOD[1])
    # Emerald ring above the grip, the OmnessEmpire detail.
    for t, x, y in points:
        if 0.26 <= t <= 0.33:
            for dx, dy, shade in ((0, 0, 2), (1, 0, 1), (0, 1, 1), (1, 1, 0), (-1, 0, 1), (0, -1, 2)):
                put(x + dx, y + dy, EMERALD[shade])
    # Steel reel with an emerald core.
    cx, cy = 13, 25
    for x in range(cx - 3, cx + 4):
        for y in range(cy - 3, cy + 4):
            d = math.hypot(x - cx, y - cy)
            if d <= 3.2:
                put(x, y, EMERALD[2] if d < 0.8 else EMERALD[1] if d < 1.6 else STEEL[1] if x + y < cx + cy else STEEL[0])
    put(cx - 2, cy - 2, STEEL[2])
    put(tip[0], tip[1], EMERALD[2])
    return px


def sparkle():
    """Eight 64x64 frames: a light running around the icon's border."""
    frames, size, px = 8, 64, {}
    border = [(x, 1) for x in range(4, 60)] + [(62, y) for y in range(4, 60)] + [(x, 62) for x in range(59, 3, -1)] + [(1, y) for y in range(59, 3, -1)]
    for f in range(frames):
        for i in range(len(border)):
            for offset in (0, len(border) // 2):
                behind = (f * len(border) // (frames * 2) + offset - i) % len(border)
                if behind < 26:
                    x, y = border[i]
                    alpha = int(235 * (1 - behind / 26))
                    color = EMERALD[2] if behind < 6 else EMERALD[1]
                    for dx, dy in ((0, 0), (0, 1 if y < 32 else -1) if y in (1, 62) else (1 if x < 32 else -1, 0)):
                        old = px.get((x + dx, y + dy + f * size), (0, 0, 0, 0))
                        if alpha > old[3]:
                            px[(x + dx, y + dy + f * size)] = (*color, alpha)
    return size, size * frames, px


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def model(name):
    return {"type": "minecraft:model", "model": name}


def text_case(index, value, then, otherwise):
    return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index,
            "cases": [{"when": value, "model": then}], "fallback": otherwise}


def cast(on_true, on_false):
    return {"type": "minecraft:condition", "property": "minecraft:fishing_rod/cast", "on_true": on_true, "on_false": on_false}


def frames(first, second, rest):
    """The item cooldown runs from 1 to 0, so it plays two short frames before the resting pose."""
    return {"type": "minecraft:range_dispatch", "property": "minecraft:cooldown", "fallback": rest,
            "entries": [{"threshold": 0.01, "model": second}, {"threshold": 0.5, "model": first}]}


def rod_definition(kind):
    m = lambda pose: model(f"omnessvoidfishing:item/{kind}/{pose}")
    idle = m("idle") if kind == "void_rod" else model("minecraft:item/fishing_rod")
    out = m("cast") if kind == "void_rod" else model("minecraft:item/fishing_rod_cast")
    animated = cast(text_case(2, "pull", m("pull"), text_case(2, "taut", m("taut"), frames(m("swing_1"), m("swing_2"), out))),
                    frames(m("swing_2"), m("reel"), idle))
    return text_case(1, "animated", animated, cast(out, idle))


def main():
    write(OUT / "pack.mcmeta", {"pack": {"description": "OmnessVoidFishing for OmnessEmpire", "min_format": [104, 0], "max_format": 104}})

    poses = {
        "idle": rod((28, 3), (15, 15), (28, 14)),
        "cast": rod((28, 3), (15, 15)),
        "swing_1": rod((20, 2), (16, 17)),
        "swing_2": rod((30, 8), (15, 11)),
        "pull": rod((30, 9), (18, 8)),
        "taut": rod((30, 14), (21, 5)),
        "reel": rod((24, 2), (15, 16)),
    }
    for pose, pixels in poses.items():
        png(NS / "textures/item/void_rod" / f"{pose}.png", 32, 32, pixels)
        write(NS / "models/item/void_rod" / f"{pose}.json",
              {"parent": "minecraft:item/handheld_rod", "textures": {"layer0": f"omnessvoidfishing:item/void_rod/{pose}"}})

    # Animations without custom textures: the vanilla rod, only turned in the hand.
    turns = {"swing_1": 24, "swing_2": -14, "pull": 8, "taut": 14, "reel": 12}
    for pose, turn in turns.items():
        texture = "fishing_rod" if pose == "reel" else "fishing_rod_cast"
        display = {}
        for hand, sign in (("right", 1), ("left", -1)):
            display[f"thirdperson_{hand}hand"] = {"rotation": [0, 90 * sign, (55 + turn) * sign], "translation": [0, 4.0, 2.5], "scale": [0.85] * 3}
            display[f"firstperson_{hand}hand"] = {"rotation": [0, 90 * sign, (25 + turn) * sign], "translation": [0, 1.6, 0.8], "scale": [0.68] * 3}
        write(NS / "models/item/vanilla_rod" / f"{pose}.json",
              {"parent": "minecraft:item/handheld_rod", "textures": {"layer0": f"minecraft:item/{texture}"}, "display": display})

    # Every rod without our marker falls through to the unchanged vanilla definition.
    vanilla = cast(model("minecraft:item/fishing_rod_cast"), model("minecraft:item/fishing_rod"))
    write(OUT / "assets/minecraft/items/fishing_rod.json", {
        "hand_animation_on_swap": False,
        "model": text_case(0, "omness_void_rod", rod_definition("void_rod"),
                           text_case(0, "omness_void_rod_vanilla", rod_definition("vanilla_rod"), vanilla))})

    width, height, pixels = sparkle()
    png(NS / "textures/item/sparkle.png", width, height, pixels)
    write(NS / "textures/item/sparkle.png.mcmeta", {"animation": {"frametime": 3}})
    for name in ENCHANTS:
        icon = f"omnessvoidfishing:item/enchant/{name}"
        write(NS / "models/item/enchant" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": icon}})
        write(NS / "models/item/enchant_animated" / f"{name}.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": icon, "layer1": "omnessvoidfishing:item/sparkle"}})
        for folder in ("enchant", "enchant_animated"):
            write(NS / "items" / folder / f"{name}.json", {"model": model(f"omnessvoidfishing:item/{folder}/{name}")})


if __name__ == "__main__":
    main()
