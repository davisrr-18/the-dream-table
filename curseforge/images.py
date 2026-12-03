"""Generates the mod icon, CurseForge cover and gallery images from the real Dream Table model and game textures.

usage: python3 curseforge/images.py [--out DIR] [--icon PATH]
"""
import argparse, json, math, random, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import render as R  # noqa: E402

ROOT = R.ROOT
ITEM_MODEL = ROOT / "common/src/main/resources/assets/the_dream_table/models/item/dream_table.json"
FONT_DIR = Path.home() / ".local/share/fonts/JetBrainsMono/fonts/ttf"
FONT_XB = str(FONT_DIR / "JetBrainsMono-ExtraBold.ttf")
FONT_B = str(FONT_DIR / "JetBrainsMono-Bold.ttf")
FONT_M = str(FONT_DIR / "JetBrainsMono-Medium.ttf")

# Palette from screen/ui/Theme.java and banners.py
NAVY_DARK = (5, 22, 46)
NAVY = (6, 39, 79)
BLUE_DEEP = (14, 54, 102)
BLUE = (43, 109, 167)
CYAN = (56, 190, 251)
CYAN_SOFT = (127, 235, 253)
CREAM = (244, 236, 223)
CREAM_SHADE = (221, 211, 192)
CARD = (251, 247, 240)
INK = (16, 42, 74)
MUTED = (78, 104, 134)
BRASS = (194, 139, 50)
WHITE = (255, 255, 255)


def font(path, size):
    return ImageFont.truetype(path, size)


def blueprint_bg(w, h, glow_center, glow_radius, grid=32, seed="dream"):
    """Deep blueprint navy backdrop with subtle radial gradient, architectural grid and cyan glow."""
    bg = Image.new("RGBA", (w, h), NAVY_DARK + (255,))
    # Vertical gradient
    px = bg.load()
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(NAVY_DARK[0] * (1 - t) + BLUE_DEEP[0] * t * 0.85)
        g = int(NAVY_DARK[1] * (1 - t) + BLUE_DEEP[1] * t * 0.85)
        b = int(NAVY_DARK[2] * (1 - t) + BLUE_DEEP[2] * t * 0.92)
        for x in range(w):
            px[x, y] = (r, g, b, 255)

    # Blueprint grid
    overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    for x in range(0, w, grid):
        alpha = 26 if (x // grid) % 4 == 0 else 12
        d.line([(x, 0), (x, h)], fill=CYAN + (alpha,), width=1)
    for y in range(0, h, grid):
        alpha = 26 if (y // grid) % 4 == 0 else 12
        d.line([(0, y), (w, y)], fill=CYAN + (alpha,), width=1)
    bg = Image.alpha_composite(bg, overlay)

    # Radial holographic cyan glow behind the table
    gx, gy = glow_center
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for step in range(18, 0, -1):
        rad = int(glow_radius * step / 18)
        alpha = int(16 * (1 - step / 20))
        gd.ellipse([gx - rad, gy - rad, gx + rad, gy + rad], fill=CYAN + (alpha,))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=max(6, glow_radius // 10)))
    bg = Image.alpha_composite(bg, glow)

    # Crisp pixel sparkles (same style as banners.py)
    rng = random.Random(seed)
    sp = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sp)
    count = max(14, (w * h) // 26000)
    for _ in range(count):
        sx = rng.randrange(24, w - 24)
        sy = rng.randrange(24, h - 24)
        dist = math.hypot(sx - gx, sy - gy)
        if dist < glow_radius * 0.45:
            continue
        s = rng.choice([2, 3, 4])
        col = CYAN_SOFT + (170,) if rng.random() < 0.45 else (201, 221, 238, 120)
        sd.rectangle([sx, sy, sx + s - 1, sy + s - 1], fill=col)
        if s >= 3 and rng.random() < 0.4:
            sd.rectangle([sx - s, sy, sx + 2 * s - 1, sy + s - 1], fill=CYAN + (95,))
            sd.rectangle([sx, sy - s, sx + s - 1, sy + 2 * s - 1], fill=CYAN + (95,))
    return Image.alpha_composite(bg, sp)


def cube_model(top, side, front=None, bottom=None):
    front = front or side
    bottom = bottom or top
    return {
        "textures": {"top": top, "bottom": bottom, "side": side, "front": front},
        "elements": [{
            "from": [0, 0, 0], "to": [16, 16, 16],
            "faces": {
                "up": {"texture": "#top"}, "down": {"texture": "#bottom"},
                "north": {"texture": "#front"}, "south": {"texture": "#side"},
                "east": {"texture": "#side"}, "west": {"texture": "#side"},
            },
        }],
    }


def render_block_icon(top, side, size, front=None, bottom=None, yaw=225):
    return R.render(cube_model(top, side, front, bottom), size=size, yaw=yaw, pitch=30, scale=0.60, supersample=2)


def render_item_icon(tex_name, size):
    tex = R.texture(tex_name)
    pad = max(2, size // 10)
    inner = size - 2 * pad
    scaled = tex.resize((inner, inner), Image.NEAREST)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(scaled, (pad, pad), scaled)
    return out


def drop_shadow(img, offset=(0, 8), radius=10, opacity=120):
    alpha = img.split()[3]
    sh = Image.new("RGBA", img.size, (2, 10, 24, 0))
    sh.putalpha(alpha.point(lambda a: int(a * opacity / 255)))
    sh = sh.filter(ImageFilter.GaussianBlur(radius=radius))
    out = Image.new("RGBA", (img.width + abs(offset[0]) + radius * 2, img.height + abs(offset[1]) + radius * 2), (0, 0, 0, 0))
    out.paste(sh, (radius + max(0, offset[0]), radius + max(0, offset[1])), sh)
    out.paste(img, (radius + max(0, -offset[0]), radius + max(0, -offset[1])), img)
    return out


def draw_frame_box(draw, box, fill, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3):
    x1, y1, x2, y2 = box
    draw.rectangle([x1, y1, x2, y2], fill=outer)
    draw.rectangle([x1 + border, y1 + border, x2 - border, y2 - border], fill=mid)
    draw.rectangle([x1 + border * 2, y1 + border * 2, x2 - border * 2, y2 - border * 2], fill=fill)
    if shadow:
        draw.rectangle([x1 + border * 2, y2 - border * 3, x2 - border * 2, y2 - border * 2], fill=shadow)


def corner_ticks(draw, w, h, inset=14, length=18, width=3, color=CYAN):
    for (x, y, dx, dy) in [
        (inset, inset, 1, 1),
        (w - 1 - inset, inset, -1, 1),
        (inset, h - 1 - inset, 1, -1),
        (w - 1 - inset, h - 1 - inset, -1, -1),
    ]:
        draw.line([(x, y), (x + dx * length, y)], fill=color, width=width)
        draw.line([(x, y), (x, y + dy * length)], fill=color, width=width)


def make_icon(table_model, size):
    bg = blueprint_bg(size, size, (size // 2, int(size * 0.44)), int(size * 0.44), grid=max(16, size // 12), seed=f"icon-{size}")
    table = R.render(table_model, size=int(size * 0.88), yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=3)
    table_sh = drop_shadow(table, offset=(0, max(4, size // 48)), radius=max(4, size // 36), opacity=140)
    bg.alpha_composite(table_sh, ((size - table_sh.width) // 2, (size - table_sh.height) // 2 + size // 40))
    d = ImageDraw.Draw(bg)
    b = max(3, size // 64)
    d.rectangle([0, 0, size - 1, size - 1], outline=NAVY, width=b)
    d.rectangle([b, b, size - 1 - b, size - 1 - b], outline=BLUE, width=max(2, b - 1))
    corner_ticks(d, size, size, inset=max(10, size // 22), length=max(12, size // 16), width=max(2, size // 128), color=CYAN_SOFT)
    return bg.convert("RGB")


def make_cover(table_model, size=1024):
    s = size / 1024
    p = lambda v: round(v * s)
    w = h = size
    bg = blueprint_bg(w, h, (w // 2, p(415)), p(390), grid=p(48), seed="cover-1024")
    table = R.render(table_model, size=p(720), yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=3)
    table_sh = drop_shadow(table, offset=(0, p(14)), radius=p(18), opacity=150)
    bg.alpha_composite(table_sh, ((w - table_sh.width) // 2, p(54)))

    d = ImageDraw.Draw(bg)
    # Bottom blueprint title bar
    b_outer = p(8)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=b_outer)
    d.rectangle([b_outer, b_outer, w - 1 - b_outer, h - 1 - b_outer], outline=BLUE, width=p(4))
    corner_ticks(d, w, h, inset=p(28), length=p(34), width=p(4), color=CYAN_SOFT)

    f_title = font(FONT_XB, p(66))
    f_sub = font(FONT_B, p(25))
    title = "THE DREAM TABLE"
    tb = d.textbbox((0, 0), title, font=f_title)
    tx = (w - (tb[2] - tb[0])) // 2
    ty = p(808)
    d.text((tx + p(4), ty + p(4)), title, font=f_title, fill=NAVY_DARK)
    d.text((tx, ty), title, font=f_title, fill=WHITE)

    # Thin cyan accent line
    d.rectangle([w // 2 - p(190), ty + p(84), w // 2 + p(190), ty + p(88)], fill=CYAN)

    sub = "Pick a build. Place the hologram. Watch it build itself."
    sb = d.textbbox((0, 0), sub, font=f_sub)
    sx = (w - (sb[2] - sb[0])) // 2
    sy = ty + p(104)
    d.text((sx + p(2), sy + p(2)), sub, font=f_sub, fill=NAVY_DARK)
    d.text((sx, sy), sub, font=f_sub, fill=CYAN_SOFT)
    return bg.convert("RGB")


def make_gallery_table_recipe(table_model):
    w, h = 1280, 720
    bg = blueprint_bg(w, h, (330, 355), 310, grid=40, seed="gallery-recipe")

    # Left: large table showcase
    table = R.render(table_model, size=560, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=3)
    table_sh = drop_shadow(table, offset=(0, 12), radius=16, opacity=150)
    bg.alpha_composite(table_sh, (330 - table_sh.width // 2, 345 - table_sh.height // 2))

    d = ImageDraw.Draw(bg)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=6)
    d.rectangle([6, 6, w - 7, h - 7], outline=BLUE, width=3)
    corner_ticks(d, w, h, inset=22, length=26, width=3, color=CYAN_SOFT)

    f_h1 = font(FONT_XB, 34)
    f_h2 = font(FONT_B, 22)
    f_body = font(FONT_M, 18)
    f_small = font(FONT_B, 16)

    # Left label pill
    d.text((54, 42), "THE DREAM TABLE", font=f_h1, fill=WHITE)
    d.text((54, 86), "Projection Table · Animated Light & Crystals", font=f_body, fill=CYAN_SOFT)
    caption = "Hologram floats while idle · Farm miniature replaces it once chosen"
    d.text((54, 672), caption, font=f_small, fill=(195, 220, 242))
    assert 54 + d.textlength(caption, font=f_small) <= w - 54, caption

    # Right: Cream card with Crafting Recipe
    card = (645, 72, 1228, 652)
    draw_frame_box(d, card, CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=4)
    # Card header bar
    d.rectangle([card[0] + 8, card[1] + 8, card[2] - 8, card[1] + 68], fill=BLUE)
    d.rectangle([card[0] + 8, card[1] + 66, card[2] - 8, card[1] + 70], fill=NAVY)
    d.text((card[0] + 28, card[1] + 22), "CRAFTING RECIPE", font=f_h2, fill=WHITE)

    # 3x3 Crafting Grid + arrow + output slot
    slot = 86
    gap = 8
    gx0 = card[0] + 44
    gy0 = card[1] + 114

    lapis = render_item_icon("minecraft:item/lapis_lazuli", slot - 16)
    amethyst = render_item_icon("minecraft:item/amethyst_shard", slot - 16)
    oak = render_block_icon("minecraft:block/oak_planks", "minecraft:block/oak_planks", slot - 10)
    mini_table = R.render(table_model, size=slot + 8, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)

    grid_items = [
        [lapis, lapis, lapis],
        [oak, amethyst, oak],
        [lapis, oak, lapis],
    ]
    for r in range(3):
        for c in range(3):
            sx = gx0 + c * (slot + gap)
            sy = gy0 + r * (slot + gap)
            d.rectangle([sx, sy, sx + slot, sy + slot], fill=BLUE, outline=NAVY, width=2)
            d.rectangle([sx + 3, sy + 3, sx + slot - 3, sy + slot - 3], fill=CARD)
            icon = grid_items[r][c]
            bg.alpha_composite(icon, (sx + (slot - icon.width) // 2, sy + (slot - icon.height) // 2))

    # Arrow
    ax = gx0 + 3 * slot + 2 * gap + 24
    ay = gy0 + slot + gap + slot // 2
    d.rectangle([ax, ay - 8, ax + 46, ay + 8], fill=BLUE)
    d.polygon([(ax + 44, ay - 22), (ax + 74, ay), (ax + 44, ay + 22)], fill=BLUE)

    # Output slot
    ox = ax + 96
    oy = gy0 + slot + gap - 10
    osize = slot + 20
    d.rectangle([ox - 3, oy - 3, ox + osize + 3, oy + osize + 3], fill=CYAN, outline=NAVY, width=3)
    d.rectangle([ox + 3, oy + 3, ox + osize - 3, oy + osize - 3], fill=NAVY_DARK)
    bg.alpha_composite(mini_table, (ox + (osize - mini_table.width) // 2, oy + (osize - mini_table.height) // 2))

    # Ingredient legend (stacked cleanly inside the card)
    ly = gy0 + 3 * slot + 2 * gap + 24
    d.line([(card[0] + 32, ly - 12), (card[2] - 32, ly - 12)], fill=CREAM_SHADE, width=2)
    legend = [
        (lapis, "5× Lapis Lazuli"),
        (oak, "3× Oak Planks"),
        (amethyst, "1× Amethyst Shard"),
    ]
    for row_i, (icon, label) in enumerate(legend):
        rx = card[0] + 44 + (row_i % 2) * 265
        ry = ly + (row_i // 2) * 44
        small = icon.resize((32, 32), Image.LANCZOS)
        bg.alpha_composite(small, (rx, ry))
        d.text((rx + 42, ry + 7), label, font=f_small, fill=INK)
        assert rx + 42 + d.textlength(label, font=f_small) <= card[2] - 20, label

    note = "Also in the Redstone creative tab."
    d.text((card[0] + 44, ly + 98), note, font=f_small, fill=MUTED)
    assert card[0] + 44 + d.textlength(note, font=f_small) <= card[2] - 20, note
    return bg.convert("RGB")


def make_gallery_builds(table_model):
    w, h = 1280, 720
    bg = blueprint_bg(w, h, (640, 120), 420, grid=40, seed="gallery-builds")
    d = ImageDraw.Draw(bg)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=6)
    d.rectangle([6, 6, w - 7, h - 7], outline=BLUE, width=3)

    # Top header bar
    d.rectangle([28, 24, w - 28, 108], fill=BLUE, outline=NAVY, width=4)
    d.rectangle([32, 28, w - 32, 32], fill=CYAN_SOFT)
    mini = R.render(table_model, size=74, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)
    bg.alpha_composite(mini, (44, 29))

    f_title = font(FONT_XB, 30)
    f_sub = font(FONT_M, 17)
    f_cat = font(FONT_XB, 19)
    f_item = font(FONT_B, 16)
    f_foot = font(FONT_B, 16)

    d.text((130, 36), "FARMS, UTILITIES & YOUR OWN SCHEMATICS", font=f_title, fill=WHITE)
    d.text((130, 73), "Built-in vanilla designs + .nbt / .schem / .litematic imports · Fabric, NeoForge & Forge", font=f_sub, fill=CYAN_SOFT)

    # Four category columns
    cats = [
        ("PLANT FARMS", [
            (render_item_icon("minecraft:item/sugar_cane", 36), "Sugar Cane Farm"),
            (render_item_icon("minecraft:item/bamboo", 36), "Bamboo Farm"),
            (render_block_icon("minecraft:block/cactus_top", "minecraft:block/cactus_side", 36), "Cactus Farm"),
            (render_item_icon("minecraft:item/wheat", 36), "Crop Farm"),
            (render_item_icon("minecraft:block/oak_sapling", 36), "Tree Farm"),
        ]),
        ("MOB FARMS", [
            (render_item_icon("minecraft:item/bone", 36), "Mob Farm"),
            (render_item_icon("minecraft:item/gunpowder", 36), "Creeper Farm"),
            (render_item_icon("minecraft:item/beef", 36), "Animal Farm"),
            (render_item_icon("minecraft:item/feather", 36), "Chicken Farm"),
        ]),
        ("RESOURCE FARMS", [
            (render_item_icon("minecraft:item/iron_ingot", 36), "Iron Farm"),
            (render_item_icon("minecraft:item/gold_ingot", 36), "Nether Gold Farm"),
            (render_item_icon("minecraft:item/honey_bottle", 36), "Honey Farm"),
            (render_item_icon("minecraft:item/lava_bucket", 36), "Lava Farm"),
        ]),
        ("UTILITIES", [
            (render_block_icon("minecraft:block/furnace_top", "minecraft:block/furnace_side", 36, "minecraft:block/furnace_front"), "Auto Furnace Smelter"),
            (render_block_icon("minecraft:block/blast_furnace_top", "minecraft:block/blast_furnace_side", 36, "minecraft:block/blast_furnace_front"), "Auto Blast Furnace"),
            (render_block_icon("minecraft:block/smoker_top", "minecraft:block/smoker_side", 36, "minecraft:block/smoker_front", "minecraft:block/smoker_bottom"), "Auto Smoker Smelter"),
        ]),
    ]

    col_w = 286
    col_gap = 20
    x0 = 38
    y0 = 132
    col_h = 418

    for idx, (heading, entries) in enumerate(cats):
        cx = x0 + idx * (col_w + col_gap)
        draw_frame_box(d, (cx, y0, cx + col_w, y0 + col_h), CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
        d.rectangle([cx + 6, y0 + 6, cx + col_w - 6, y0 + 48], fill=BLUE_DEEP if idx == 3 else BLUE)
        d.text((cx + 18, y0 + 15), heading, font=f_cat, fill=CYAN_SOFT if idx == 3 else WHITE)

        ey = y0 + 62
        for icon, name in entries:
            d.rectangle([cx + 14, ey, cx + col_w - 14, ey + 56], fill=CARD, outline=BLUE, width=2)
            d.rectangle([cx + 22, ey + 8, cx + 62, ey + 48], fill=CREAM, outline=CREAM_SHADE, width=1)
            bg.alpha_composite(icon, (cx + 24, ey + 10))
            d.text((cx + 70, ey + 19), name, font=f_item, fill=INK)
            assert cx + 70 + d.textlength(name, font=f_item) <= cx + col_w - 18, name
            ey += 68

        if idx == 3:
            d.rectangle([cx + 14, ey + 8, cx + col_w - 14, y0 + col_h - 18], fill=NAVY_DARK, outline=CYAN, width=2)
            d.text((cx + 26, ey + 26), "NEW IN 1.6.2", font=font(FONT_XB, 15), fill=CYAN)
            d.text((cx + 26, ey + 52), "Remade smelters +", font=font(FONT_M, 15), fill=WHITE)
            d.text((cx + 26, ey + 74), "Auto Smoker Smelter", font=font(FONT_M, 15), fill=CYAN_SOFT)

    # Bottom feature strip (text-only explanation cards)
    by = 574
    features = [
        ("My Schematics", ".nbt, .schem & .litematic"),
        ("Capture Area", "Save builds in-world"),
        ("Build Queue", "Line up to 8 builds"),
        ("My Builds", "Keep Loaded & Repair"),
    ]
    fw = 286
    f_desc = font(FONT_M, 15)
    for idx, (title, desc) in enumerate(features):
        fx = x0 + idx * (fw + col_gap)
        draw_frame_box(d, (fx, by, fx + fw, by + 114), BLUE_DEEP, outer=NAVY, mid=CYAN, shadow=None, border=3)
        d.text((fx + 20, by + 28), title, font=f_cat, fill=WHITE)
        d.text((fx + 20, by + 58), desc, font=f_desc, fill=CYAN_SOFT)
        assert fx + 20 + d.textlength(title, font=f_cat) <= fx + fw - 16, title
        assert fx + 20 + d.textlength(desc, font=f_desc) <= fx + fw - 16, desc

    return bg.convert("RGB")


def draw_keycap(draw, x, y, label, f, fill=NAVY_DARK, border=CYAN, fg=WHITE, min_w=42):
    tw = draw.textlength(label, font=f)
    w = max(min_w, int(tw) + 22)
    h = 36
    draw.rectangle([x, y, x + w, y + h], fill=fill, outline=border, width=2)
    draw.rectangle([x + 2, y + h - 4, x + w - 2, y + h - 2], fill=BLUE)
    draw.text((x + (w - tw) / 2, y + 7), label, font=f, fill=fg)
    return w


def make_gallery_placement(table_model):
    w, h = 1280, 720
    bg = blueprint_bg(w, h, (350, 390), 340, grid=40, seed="gallery-placement")
    d = ImageDraw.Draw(bg)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=6)
    d.rectangle([6, 6, w - 7, h - 7], outline=BLUE, width=3)

    # Top banner
    d.rectangle([28, 24, w - 28, 106], fill=BLUE, outline=NAVY, width=4)
    d.rectangle([32, 28, w - 32, 32], fill=CYAN_SOFT)
    mini = R.render(table_model, size=72, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)
    bg.alpha_composite(mini, (44, 29))

    f_title = font(FONT_XB, 30)
    f_sub = font(FONT_M, 17)
    f_h2 = font(FONT_XB, 21)
    f_item = font(FONT_B, 17)
    f_body = font(FONT_M, 15)
    f_key = font(FONT_XB, 16)

    d.text((130, 35), "HOLOGRAM PLACEMENT & MAP MODE", font=f_title, fill=WHITE)
    d.text((130, 72), "Preview the full footprint, rotate & mirror in 8 orientations before placing a single block", font=f_sub, fill=CYAN_SOFT)

    # Left: Isometric holographic footprint diagram
    box_l = (38, 130, 668, 686)
    draw_frame_box(d, box_l, NAVY_DARK, outer=NAVY, mid=BLUE, shadow=None, border=3)
    # Isometric ground grid inside left panel
    cx, cy = 353, 382
    for i in range(-4, 5):
        # Grid lines
        p1 = (cx + i * 24 - 4 * 24, cy + i * 12 + 4 * 12)
        p2 = (cx + i * 24 + 4 * 24, cy + i * 12 - 4 * 12)
        d.line([p1, p2], fill=(18, 62, 108), width=1)
        p3 = (cx - 4 * 24 + i * 24, cy - 4 * 12 - i * 12)
        p4 = (cx + 4 * 24 + i * 24, cy + 4 * 12 - i * 12)
        d.line([p3, p4], fill=(18, 62, 108), width=1)

    # Green valid footprint diamond
    poly = [(cx, cy - 102), (cx + 196, cy - 4), (cx, cy + 94), (cx - 196, cy - 4)]
    d.polygon(poly, fill=(14, 72, 54), outline=(74, 222, 128), width=3)
    # Ghost blocks inside footprint (tiny isometric cubes)
    ghost = render_block_icon("minecraft:block/moss_block", "minecraft:block/moss_block", 44)
    glass = render_block_icon("minecraft:block/glass", "minecraft:block/glass", 44)
    for gx, gy, ico in [(cx - 48, cy - 32, ghost), (cx + 10, cy - 32, ghost), (cx - 19, cy - 60, glass), (cx - 19, cy - 4, glass)]:
        bg.alpha_composite(ico, (gx - ico.width // 2, gy - ico.height // 2))

    # Table beside the footprint (above legend)
    table_small = R.render(table_model, size=104, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)
    bg.alpha_composite(table_small, (cx - 246, cy + 28))
    d.text((64, 152), "LIVE WORLD HOLOGRAM", font=f_h2, fill=CYAN_SOFT)
    d.text((64, 182), "Color shows server check before you build:", font=f_body, fill=(205, 226, 246))

    # Legend pills at bottom of left panel
    pills = [
        ((74, 222, 128), "GREEN: Ready to build"),
        ((248, 113, 113), "RED: Overlap / Protected / Border"),
        ((56, 190, 251), "BLUE: Queued build outline"),
    ]
    py = 576
    for col, txt in pills:
        d.rectangle([62, py, 78, py + 16], fill=col)
        d.text((90, py - 1), txt, font=f_item, fill=WHITE)
        py += 28

    # Right: Controls & Placement features
    box_r = (692, 130, 1242, 686)
    draw_frame_box(d, box_r, CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
    d.rectangle([698, 136, 1236, 184], fill=BLUE)
    d.text((718, 149), "PLACEMENT CONTROLS", font=f_h2, fill=WHITE)

    controls = [
        ("R-CLICK", "Anchor Hologram", "Lock or move the build spot on any block."),
        ("R", "Rotate 90°", "Turn the build around its geometric center."),
        ("M", "Mirror", "Flip left-to-right; 8 orientations saved."),
        ("H", "Toggle Layers", "Show active + next layer, or whole build."),
        ("G", "Top-Down Map Mode", "Free overhead camera to aim large builds."),
        ("K", "Capture Area", "Mark two corners to save a world structure."),
    ]
    cy_row = 204
    for key_lbl, title, desc in controls:
        d.rectangle([714, cy_row, 1220, cy_row + 70], fill=CARD, outline=BLUE, width=2)
        kw = draw_keycap(d, 728, cy_row + 17, key_lbl, f_key, min_w=46)
        tx = 728 + kw + 14
        f_desc = font(FONT_M, 14)
        d.text((tx, cy_row + 12), title, font=f_item, fill=INK)
        d.text((tx, cy_row + 38), desc, font=f_desc, fill=MUTED)
        assert tx + d.textlength(title, font=f_item) <= 1208, title
        assert tx + d.textlength(desc, font=f_desc) <= 1208, desc
        cy_row += 78

    return bg.convert("RGB")


def make_gallery_delivery_menu(table_model):
    w, h = 1280, 720
    bg = blueprint_bg(w, h, (640, 360), 420, grid=40, seed="gallery-menu")
    d = ImageDraw.Draw(bg)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=6)
    d.rectangle([6, 6, w - 7, h - 7], outline=BLUE, width=3)

    d.rectangle([28, 24, w - 28, 106], fill=BLUE, outline=NAVY, width=4)
    d.rectangle([32, 28, w - 32, 32], fill=CYAN_SOFT)
    mini = R.render(table_model, size=72, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)
    bg.alpha_composite(mini, (44, 29))

    f_title = font(FONT_XB, 30)
    f_sub = font(FONT_M, 17)
    f_h2 = font(FONT_XB, 20)
    f_item = font(FONT_B, 17)
    f_body = font(FONT_M, 15)

    d.text((130, 35), "TABLE MENU, DELIVERY & MATERIAL SWAPS", font=f_title, fill=WHITE)
    d.text((130, 72), "Deliver from inventory or nearby chests, swap block styles, and tune build speed", font=f_sub, fill=CYAN_SOFT)

    # Left card: Adaptive 4-Tab Menu & Delivery
    draw_frame_box(d, (38, 130, 628, 686), CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
    d.rectangle([44, 136, 622, 184], fill=BLUE)
    d.text((64, 149), "REQUIREMENTS & DELIVERY", font=f_h2, fill=WHITE)

    # Mock 4 tabs strip
    gear_icon = render_item_icon("the_dream_table:gui/gear", 22)
    tabs = [
        (render_block_icon("minecraft:block/oak_planks", "minecraft:block/oak_planks", 22), "Build", True),
        (render_block_icon("minecraft:block/lodestone_top", "minecraft:block/lodestone_side", 22), "My Builds", False),
        (render_item_icon("minecraft:item/book", 22), "My Schematics", False),
        (gear_icon, "Settings", False),
    ]
    tx = 56
    ty = 198
    for icon, label, active in tabs:
        tw = int(d.textlength(label, font=font(FONT_B, 14))) + 44
        d.rectangle([tx, ty, tx + tw, ty + 34], fill=CARD if active else (228, 220, 205), outline=CYAN if active else BLUE, width=2)
        bg.alpha_composite(icon, (tx + 7, ty + 6))
        d.text((tx + 33, ty + 9), label, font=font(FONT_B, 14), fill=INK)
        tx += tw + 6

    delivery_rows = [
        ("Material Slots", "Drop or shift-click items; partial builds pause safely."),
        ("Deliver All", "Pull every needed item from your inventory in one click."),
        ("Deliver From Nearby", "Pull from chests & barrels within 6 blocks (skips locks)."),
        ("Free Water & Creative", "Nearby infinite water fills water steps automatically."),
    ]
    ry = 250
    for title, desc in delivery_rows:
        d.rectangle([56, ry, 610, ry + 88], fill=CARD, outline=BLUE, width=2)
        d.rectangle([56, ry, 62, ry + 88], fill=BLUE)
        d.text((78, ry + 18), title, font=f_item, fill=INK)
        d.text((78, ry + 47), desc, font=f_body, fill=MUTED)
        assert 78 + d.textlength(desc, font=f_body) <= 600, desc
        ry += 104

    # Right card: Swaps & Build Speeds
    draw_frame_box(d, (652, 130, 1242, 686), CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
    d.rectangle([658, 136, 1236, 184], fill=BLUE)
    d.text((678, 149), "MATERIAL SWAPS & BUILD SPEEDS", font=f_h2, fill=WHITE)

    # Material Swaps box
    d.rectangle([670, 200, 1224, 344], fill=CARD, outline=BLUE, width=2)
    d.text((688, 214), "Material Swaps (Shape-Matched)", font=f_item, fill=INK)
    d.text((688, 240), "Swap planks, glass, stairs, slabs or beds before use.", font=f_body, fill=MUTED)
    oak = render_block_icon("minecraft:block/oak_planks", "minecraft:block/oak_planks", 44)
    spruce = render_block_icon("minecraft:block/oak_log_top", "minecraft:block/oak_log", 44)
    glass = render_block_icon("minecraft:block/glass", "minecraft:block/glass", 44)
    bg.alpha_composite(oak, (694, 278))
    d.text((750, 290), "->", font=f_h2, fill=BLUE)
    bg.alpha_composite(spruce, (790, 278))
    d.text((854, 290), "or", font=f_body, fill=MUTED)
    bg.alpha_composite(glass, (890, 278))
    d.text((948, 290), "Old items returned", font=f_body, fill=INK)

    speeds = [
        ("Slow (25%)", "64 blocks/s default · Gentle on servers"),
        ("Normal (50%)", "128 blocks/s default · Balanced pace"),
        ("Fast (100%) + Custom", "Up to 256 blocks/s · Or slider 1%–100%"),
    ]
    sy = 364
    for title, desc in speeds:
        d.rectangle([670, sy, 1224, sy + 88], fill=CARD, outline=BLUE, width=2)
        d.rectangle([670, sy, 676, sy + 88], fill=BLUE)
        d.text((692, sy + 18), title, font=f_item, fill=INK)
        d.text((692, sy + 47), desc, font=f_body, fill=MUTED)
        assert 692 + d.textlength(desc, font=f_body) <= 1214, desc
        sy += 104

    return bg.convert("RGB")


def make_gallery_my_builds(table_model):
    w, h = 1280, 720
    bg = blueprint_bg(w, h, (640, 360), 420, grid=40, seed="gallery-mybuilds")
    d = ImageDraw.Draw(bg)
    d.rectangle([0, 0, w - 1, h - 1], outline=NAVY, width=6)
    d.rectangle([6, 6, w - 7, h - 7], outline=BLUE, width=3)

    d.rectangle([28, 24, w - 28, 106], fill=BLUE, outline=NAVY, width=4)
    d.rectangle([32, 28, w - 32, 32], fill=CYAN_SOFT)
    mini = R.render(table_model, size=72, yaw=225, pitch=30, scale=0.56, lift=2.6, supersample=2)
    bg.alpha_composite(mini, (44, 29))

    f_title = font(FONT_XB, 30)
    f_sub = font(FONT_M, 17)
    f_h2 = font(FONT_XB, 20)
    f_item = font(FONT_B, 17)
    f_body = font(FONT_M, 15)

    d.text((130, 35), "BUILD QUEUE, MY BUILDS & PROTECTION", font=f_title, fill=WHITE)
    d.text((130, 72), "Queue up to 8 builds, keep finished farms loaded, repair damage, or take them down", font=f_sub, fill=CYAN_SOFT)

    # Left: Build Queue & Safe Clearing
    draw_frame_box(d, (38, 130, 628, 686), CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
    d.rectangle([44, 136, 622, 184], fill=BLUE)
    d.text((64, 149), "BUILD QUEUE & SMART CLEARING", font=f_h2, fill=WHITE)

    left_cards = [
        ("Queue Up to 8 Builds", "Line up farms & utilities; next starts automatically."),
        ("Per-Player Sessions", "Each player keeps their own farm, swaps & progress."),
        ("Keep Projects On Break", "Breaking a table saves your project for the next one."),
        ("Safe Layer Clearing", "Never breaks chests, spawners, redstone or claims."),
    ]
    ry = 204
    for title, desc in left_cards:
        d.rectangle([56, ry, 610, ry + 104], fill=CARD, outline=BLUE, width=2)
        d.rectangle([56, ry, 62, ry + 104], fill=BLUE)
        d.text((78, ry + 24), title, font=f_item, fill=INK)
        d.text((78, ry + 54), desc, font=f_body, fill=MUTED)
        assert 78 + d.textlength(desc, font=f_body) <= 600, desc
        ry += 118

    # Right: My Builds Management
    draw_frame_box(d, (652, 130, 1242, 686), CREAM, outer=NAVY, mid=BLUE, shadow=CREAM_SHADE, border=3)
    d.rectangle([658, 136, 1236, 184], fill=BLUE_DEEP)
    d.text((678, 149), "MY BUILDS MANAGEMENT", font=f_h2, fill=CYAN_SOFT)

    right_cards = [
        ("Keep Loaded & Chunk Ticks", "Keep finished farms active while away; full-chest alerts."),
        ("Repair Missing Blocks", "Rebuilds only missing parts; keeps your own edits."),
        ("Take Down & Refund", "Disassembles blocks, chests & minecarts back to you."),
        ("Protect My Builds", "Blocks strangers, explosions & endermen from griefing."),
    ]
    ry = 204
    for title, desc in right_cards:
        d.rectangle([670, ry, 1224, ry + 104], fill=CARD, outline=BLUE, width=2)
        d.rectangle([670, ry, 676, ry + 104], fill=CYAN)
        d.text((692, ry + 24), title, font=f_item, fill=INK)
        d.text((692, ry + 54), desc, font=f_body, fill=MUTED)
        assert 692 + d.textlength(desc, font=f_body) <= 1214, desc
        ry += 118

    return bg.convert("RGB")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", type=Path, default=HERE / "media")
    parser.add_argument("--icon", type=Path, default=None, help="Also write the 256x256 mod icon.png here")
    args = parser.parse_args()
    args.out.mkdir(parents=True, exist_ok=True)

    table_model = json.loads(ITEM_MODEL.read_text())

    icon_256 = make_icon(table_model, 256)
    icon_400 = make_icon(table_model, 400)
    cover_1024 = make_cover(table_model)
    cover_2048 = make_cover(table_model, 2048)
    gal_recipe = make_gallery_table_recipe(table_model)
    gal_builds = make_gallery_builds(table_model)
    gal_placement = make_gallery_placement(table_model)
    gal_delivery = make_gallery_delivery_menu(table_model)
    gal_my_builds = make_gallery_my_builds(table_model)

    outputs = {
        args.out / "icon-400.png": icon_400,
        args.out / "cover-1024.png": cover_1024,
        args.out / "cover-2048.png": cover_2048,
        args.out / "gallery-table-recipe.png": gal_recipe,
        args.out / "gallery-builds.png": gal_builds,
        args.out / "gallery-placement.png": gal_placement,
        args.out / "gallery-delivery-menu.png": gal_delivery,
        args.out / "gallery-my-builds.png": gal_my_builds,
    }
    if args.icon:
        outputs[args.icon] = icon_256
    else:
        outputs[args.out / "icon-256.png"] = icon_256

    for path, image in outputs.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path, optimize=True)
        print(path, image.size, path.stat().st_size)


if __name__ == "__main__":
    main()
