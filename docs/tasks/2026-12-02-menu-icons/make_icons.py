"""Draws the Dream Table menu icons: 16x16 pixel art in the menu's own colors. Run: python3 make_icons.py OUTDIR"""
import sys
from pathlib import Path
from PIL import Image

PAL = {
    ".": None,
    "N": (0x06, 0x27, 0x4F, 255),   # navy outline
    "B": (0x2C, 0x6C, 0xA9, 255),   # blue
    "L": (0x63, 0xA8, 0xE0, 255),   # light blue
    "C": (0x38, 0xBE, 0xFB, 255),   # cyan
    "W": (255, 255, 255, 255),
    "K": (0xF5, 0xEF, 0xE4, 255),   # cream
    "S": (0xDD, 0xD3, 0xC0, 255),   # cream shade
    "G": (0xA9, 0xB8, 0xC8, 255),   # steel
    "D": (0x6A, 0x7C, 0x92, 255),   # dark steel
    "Y": (0xE9, 0xB0, 0x30, 255),   # gold
    "y": (0xB5, 0x7C, 0x16, 255),   # dark gold
    "R": (0xC9, 0x69, 0x4A, 255),   # brick
    "r": (0x8E, 0x4A, 0x32, 255),   # dark brick
    "T": (0xB9, 0x8A, 0x55, 255),   # wood
    "t": (0x7A, 0x52, 0x30, 255),   # dark wood
    "P": (0x58, 0xB4, 0x5C, 255),   # green
    "p": (0x2F, 0x82, 0x3A, 255),   # dark green
    "E": (0xD6, 0x5A, 0x52, 255),   # red
}


class Canvas:
    def __init__(self):
        self.g = [["."] * 16 for _ in range(16)]

    def px(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.g[y][x] = c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px(x, y, c)

    def frame(self, x0, y0, x1, y1, edge, fill):
        self.rect(x0, y0, x1, y1, edge)
        self.rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill)

    def rows(self, y0, rows, x0=0):
        for dy, row in enumerate(rows):
            for dx, c in enumerate(row):
                if c != " ":
                    self.px(x0 + dx, y0 + dy, c)

    def circle(self, cx, cy, r, edge, fill):
        for y in range(16):
            for x in range(16):
                d = (x - cx) ** 2 + (y - cy) ** 2
                if d <= r * r:
                    self.px(x, y, fill)
        for y in range(16):
            for x in range(16):
                if self.g[y][x] == fill:
                    for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        if not (0 <= nx < 16 and 0 <= ny < 16) or self.g[ny][nx] == ".":
                            self.g[y][x] = edge
                            break

    def outline(self, c="N"):
        """Adds a 1 px outline around every opaque pixel that touches empty space."""
        out = [row[:] for row in self.g]
        for y in range(16):
            for x in range(16):
                if self.g[y][x] == ".":
                    for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        if 0 <= nx < 16 and 0 <= ny < 16 and self.g[ny][nx] not in (".", c):
                            out[y][x] = c
                            break
        self.g = out

    def image(self):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                col = PAL[self.g[y][x]]
                if col:
                    im.putpixel((x, y), col)
        return im


def build():  # bricks
    c = Canvas()
    c.rect(0, 3, 15, 12, "N")
    c.rect(1, 4, 14, 11, "K")
    for (y0, y1, cuts) in ((4, 5, (6,)), (7, 8, (10,)), (10, 11, (6,))):
        c.rect(1, y0, 14, y1, "R")
        for cut in cuts:
            c.rect(cut, y0, cut, y1, "K")
        c.rect(1, y0, 14, y0, "E")
    return c


def builds():  # house
    c = Canvas()
    c.rows(1, [
        "       NN       ",
        "      NEEN      ",
        "     NEEEEN     ",
        "    NEEEEEEN    ",
        "   NEEEEEEEEN   ",
        "  NEEEEEEEEEEN  ",
        " NNNNNNNNNNNNNN ",
        "  NKKKKKKKKKKN  ",
        "  NKCCKNNKCCKN  ",
        "  NKCCKTTKCCKN  ",
        "  NKKKKTTKKKKN  ",
        "  NNNNNNNNNNNN  ",
    ])
    c.px(10, 4, "N"); c.px(11, 4, "N")
    return c


def schematics():  # blueprint
    c = Canvas()
    c.frame(1, 2, 14, 13, "N", "B")
    for x in (5, 9):
        c.rect(x, 3, x, 12, "L")
    for y in (6, 9):
        c.rect(2, y, 13, y, "L")
    c.rect(3, 4, 11, 4, "W"); c.rect(3, 4, 3, 11, "W")
    c.rect(6, 7, 12, 7, "W"); c.rect(12, 7, 12, 11, "W"); c.rect(6, 11, 12, 11, "W"); c.rect(6, 7, 6, 11, "W")
    return c


def capture():  # viewfinder
    c = Canvas()
    for (x0, y0, dx, dy) in ((1, 1, 1, 1), (14, 1, -1, 1), (1, 14, 1, -1), (14, 14, -1, -1)):
        for i in range(5):
            c.px(x0 + dx * i, y0, "N"); c.px(x0, y0 + dy * i, "N")
            c.px(x0 + dx * i, y0 + dy, "C"); c.px(x0 + dx, y0 + dy * i, "C")
        c.px(x0 + dx, y0 + dy, "W")
    c.rect(7, 7, 8, 8, "N")
    c.rect(7, 4, 8, 4, "N"); c.rect(7, 11, 8, 11, "N"); c.rect(4, 7, 4, 8, "N"); c.rect(11, 7, 11, 8, "N")
    c.px(7, 7, "C"); c.px(8, 8, "C"); c.px(7, 8, "W"); c.px(8, 7, "W")
    return c


def queue():  # list of three
    c = Canvas()
    for i, y in enumerate((2, 6, 10)):
        c.frame(1, y, 4, y + 3, "N", "C" if i == 0 else "B")
        c.frame(6, y, 14, y + 3, "N", "K")
        if i == 0:
            c.rect(7, y + 1, 9, y + 2, "L")
    return c


def how():  # question mark badge
    c = Canvas()
    c.circle(7.5, 7.5, 7, "N", "B")
    c.rows(3, [
        "   WWWW   ",
        "  WWWWWW  ",
        "  WW  WW  ",
        "      WW  ",
        "     WW   ",
        "    WW    ",
        "    WW    ",
        "          ",
        "    WW    ",
        "    WW    ",
    ], 3)
    return c


def materials():  # crate
    c = Canvas()
    c.frame(1, 3, 14, 13, "N", "T")
    c.rect(2, 4, 13, 4, "K")
    c.rect(2, 8, 13, 8, "t")
    for i in range(10):
        c.px(3 + i, 5 + (i * 7) // 10 if False else 5 + min(i, 8) // 2 if False else 4, "K")
    c.rect(2, 4, 13, 4, "Y")
    c.rect(2, 12, 13, 12, "Y")
    c.rect(2, 4, 2, 12, "Y"); c.rect(13, 4, 13, 12, "Y")
    for i in range(8):
        c.px(3 + i, 5 + i, "t")
        c.px(12 - i, 5 + i, "t")
    return c


def requirements():  # clipboard with checks
    c = Canvas()
    c.frame(2, 2, 13, 14, "N", "K")
    c.rect(5, 1, 10, 3, "N"); c.rect(6, 2, 9, 2, "G")
    for i, y in enumerate((5, 8, 11)):
        c.px(4, y + 1, "P"); c.px(5, y + 2, "P"); c.px(6, y + 1, "P"); c.px(7, y, "P")
        c.rect(9, y + 1, 11, y + 1, "D")
    return c


def back():  # arrow pointing left
    c = Canvas()
    c.rows(3, [
        "      N         ",
        "     NBN        ",
        "    NBBN        ",
        "   NBBBNNNNNNN  ",
        "  NBBBBBBBBBBBN ",
        " NBBBBBBBBBBBBN ",
        "  NBBBBBBBBBBBN ",
        "   NBBBNNNNNNN  ",
        "    NBBN        ",
        "     NBN        ",
        "      N         ",
    ])
    for y in range(3, 14):
        for x in range(16):
            if c.g[y][x] == "B" and y in (7, 8):
                c.g[y][x] = "L"
    return c


def art_sprout():  # sprout on soil
    c = Canvas()
    c.rect(1, 11, 14, 14, "t"); c.rect(1, 11, 14, 11, "T"); c.rect(1, 14, 14, 14, "N")
    c.rect(0, 11, 0, 14, "N"); c.rect(15, 11, 15, 14, "N"); c.rect(1, 10, 14, 10, "N")
    c.rect(7, 5, 8, 10, "p")
    c.rows(2, [
        "NNN       NNN",
        "NPPN     NPPN",
        " NPPN   NPPN ",
        "  NPPNNNPPN  ",
        "   NNPPPNN   ",
        "     NN      ",
    ], 1)
    return c


def art_egg():  # egg
    c = Canvas()
    c.rows(2, [
        "      NNNN      ",
        "     NWWWWN     ",
        "    NWWWWKKN    ",
        "   NWWWWKKKKN   ",
        "   NWWWKKKKKN   ",
        "  NWWWKKKKKKSN  ",
        "  NWWKKKKKKKSN  ",
        "  NWKKKKKKKKSN  ",
        "  NKKKKKKKKSSN  ",
        "  NKKKKKKKSSSN  ",
        "   NKKKKKSSSN   ",
        "   NSSSSSSSSN   ",
        "    NNSSSSNN    ",
        "      NNNN      ",
    ])
    return c


def art_cog():
    c = Canvas()
    for (x0, y0, x1, y1) in ((6, 1, 9, 3), (6, 12, 9, 14), (1, 6, 3, 9), (12, 6, 14, 9),
                              (3, 3, 4, 4), (11, 3, 12, 4), (3, 11, 4, 12), (11, 11, 12, 12)):
        c.rect(x0, y0, x1, y1, "G")
    for y in range(16):
        for x in range(16):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 4.6 ** 2:
                c.px(x, y, "G")
    for y in range(16):
        for x in range(16):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 2.3 ** 2:
                c.px(x, y, "N")
    c.rect(6, 6, 9, 9, "N")
    c.rect(7, 7, 8, 8, "D")
    c.rect(3, 6, 3, 8, "W"); c.rect(6, 3, 8, 3, "W"); c.px(4, 4, "W")
    c.rect(11, 8, 12, 8, "D"); c.rect(8, 11, 8, 12, "D"); c.px(11, 11, "D")
    c.outline("N")
    return c


def art_bolt():
    c = Canvas()
    c.rows(1, [
        "      NNNNN     ",
        "     NYYYYN     ",
        "    NYYYYN      ",
        "   NYYYYN       ",
        "  NYYYYYYYYN    ",
        "  NNNNNYYYN     ",
        "      NYYN      ",
        "     NYYN       ",
        "     NYN        ",
        "    NYN         ",
        "    NN          ",
    ])
    for y in range(16):
        for x in range(16):
            if c.g[y][x] == "Y" and (x + y) % 7 == 0:
                c.g[y][x] = "W"
    return c


ICONS = {
    "build": build, "my_builds": builds, "schematics": schematics, "capture": capture, "queue": queue,
    "how_it_works": how, "materials": materials, "requirements": requirements, "back": back,
    "art_sprout": art_sprout, "art_egg": art_egg, "art_cog": art_cog, "art_bolt": art_bolt,
}

if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for name, fn in ICONS.items():
        fn().image().save(out / f"{name}.png")
    print(len(ICONS), "icons")
