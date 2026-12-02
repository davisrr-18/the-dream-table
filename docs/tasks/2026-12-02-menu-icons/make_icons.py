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


def ingot(c, x, y, main, dark, light):
    c.rect(x + 1, y, x + 5, y, light)
    c.rect(x, y + 1, x + 6, y + 2, main)
    c.rect(x + 6, y + 1, x + 6, y + 2, dark)
    c.rect(x + 1, y + 3, x + 5, y + 3, dark)
    c.px(x + 1, y + 1, light)


def build():  # hammer, head up on the left, handle down to the right
    c = Canvas()
    for k in range(8):
        c.px(7 + k, 8 + k, "T"); c.px(8 + k, 8 + k, "t")
    for i in range(5):
        for j in range(3):
            c.px(2 + i + j, 7 - i + j, "G" if j < 2 else "D")
    for i in range(4):
        c.px(3 + i, 6 - i, "W")
    c.outline("N")
    return c


def builds():  # house
    c = Canvas()
    c.rect(10, 1, 11, 5, "r")
    c.rect(10, 1, 11, 1, "R")
    for i, (x0, x1) in enumerate(((7, 8), (6, 9), (5, 10), (4, 11), (3, 12), (2, 13), (1, 14))):
        c.rect(x0, 2 + i, x1, 2 + i, "E")
        if i:
            c.px(x0, 2 + i, "R")
    c.rect(1, 8, 14, 8, "r")
    c.rect(3, 9, 12, 14, "K")
    c.rect(12, 9, 12, 14, "S")
    c.rect(7, 11, 9, 14, "T"); c.px(9, 12, "Y"); c.rect(7, 11, 7, 14, "t")
    for (x, y) in ((4, 10), (10, 10)):
        c.rect(x, y, x + 1, y + 1, "C"); c.px(x, y, "W")
    c.outline("N")
    return c


def schematics():  # rolled blueprint
    c = Canvas()
    c.rect(3, 3, 12, 12, "B")
    for x in (6, 9):
        c.rect(x, 4, x, 11, "L")
    for y in (6, 9):
        c.rect(4, y, 11, y, "L")
    for (x0, y0, x1, y1) in ((5, 5, 10, 5), (5, 10, 10, 10), (5, 5, 5, 10), (10, 5, 10, 10)):
        c.rect(x0, y0, x1, y1, "W")
    c.rect(7, 7, 8, 8, "W")
    for y0 in (1, 12):
        c.rect(1, y0, 14, y0 + 2, "K")
        c.rect(1, y0 + 2, 14, y0 + 2, "S")
        c.rect(1, y0, 1, y0 + 2, "S"); c.rect(14, y0, 14, y0 + 2, "S")
    c.outline("N")
    return c


def capture():  # camera
    c = Canvas()
    c.rect(4, 3, 7, 5, "D"); c.rect(10, 3, 12, 5, "Y")
    c.rect(1, 5, 14, 13, "G")
    c.rect(1, 5, 14, 5, "W")
    c.rect(1, 12, 14, 13, "D")
    c.rect(2, 7, 3, 8, "E")
    for y in range(16):
        for x in range(16):
            d = (x - 8) ** 2 + (y - 9.5) ** 2
            if d <= 3.9 ** 2:
                c.px(x, y, "N")
            if d <= 2.7 ** 2:
                c.px(x, y, "C")
            if d <= 1.2 ** 2:
                c.px(x, y, "B")
    c.px(7, 8, "W"); c.px(6, 9, "W")
    c.outline("N")
    return c


DIGITS = {
    "1": (".X.", ".X.", "XXX"),
    "2": ("XX.", ".X.", "XXX"),
    "3": ("XX.", ".XX", "XX."),
}


def board():
    c = Canvas()
    c.frame(2, 1, 13, 15, "N", "K")
    c.rect(5, 0, 10, 2, "N"); c.rect(6, 0, 9, 1, "G")
    return c


def requirements():  # clipboard with checks, centered in the sheet
    c = board()
    for i in range(3):
        y = 3 + i * 4
        c.px(4, y + 1, "P"); c.px(5, y + 2, "P"); c.px(6, y + 1, "P"); c.px(7, y, "P")
        c.rect(9, y + 1, 11, y + 1, "D")
    return c


def queue():  # the same clipboard, numbered
    c = board()
    for i, digit in enumerate("123"):
        y = 3 + i * 4
        for dy, row in enumerate(DIGITS[digit]):
            for dx, ch in enumerate(row):
                if ch == "X":
                    c.px(4 + dx, y + dy, "N")
        c.rect(9, y + 1, 11, y + 1, "D")
    return c


def materials():  # pile of ingots
    c = Canvas()
    ingot(c, 1, 9, "G", "D", "W")
    ingot(c, 8, 9, "Y", "y", "W")
    ingot(c, 4, 4, "Y", "y", "W")
    c.outline("N")
    return c


def art_wheat():
    c = Canvas()
    for i in range(6):
        c.px(8 - i // 2, 14 - i, "p")
    for i in range(6):
        x, y = 5 + i, 9 - i
        c.px(x, y, "Y"); c.px(x + 1, y, "Y"); c.px(x, y - 1, "Y")
        if i % 2:
            c.px(x + 1, y, "y")
    c.px(11, 3, "W"); c.px(12, 2, "Y"); c.px(12, 3, "Y")
    c.px(5, 10, "Y"); c.px(4, 10, "y"); c.px(4, 11, "p")
    c.outline("N")
    return c


def art_cow():
    c = Canvas()
    c.rect(2, 3, 13, 13, "W")
    c.rect(2, 3, 5, 5, "N"); c.rect(10, 8, 13, 10, "N"); c.rect(2, 9, 3, 11, "S")
    c.rect(1, 2, 2, 3, "T"); c.rect(13, 2, 14, 3, "T")
    c.rect(4, 7, 5, 8, "N"); c.rect(10, 6, 11, 7, "N")
    c.px(4, 7, "W"); c.px(10, 6, "W")
    c.rect(4, 10, 11, 13, "E")
    c.rect(5, 11, 6, 12, "N"); c.rect(9, 11, 10, 12, "N")
    c.outline("N")
    return c


def art_furnace():
    c = Canvas()
    c.rect(1, 2, 14, 14, "G")
    c.rect(1, 2, 14, 3, "W"); c.rect(1, 4, 14, 4, "D")
    for (x, y) in ((3, 6), (11, 6), (2, 12), (12, 13), (7, 5)):
        c.px(x, y, "D")
    c.rect(4, 7, 11, 13, "N")
    c.rect(5, 10, 10, 13, "E"); c.rect(6, 9, 9, 13, "Y"); c.rect(7, 8, 8, 10, "W")
    c.outline("N")
    return c


def art_hopper():
    c = Canvas()
    c.rect(1, 2, 14, 5, "D"); c.rect(1, 2, 14, 2, "G")
    c.rect(3, 3, 12, 4, "N")
    for i, (x0, x1) in enumerate(((2, 13), (3, 12), (4, 11), (5, 10))):
        c.rect(x0, 6 + i, x1, 6 + i, "D")
        c.px(x0, 6 + i, "G")
    c.rect(6, 10, 9, 14, "D"); c.rect(6, 10, 6, 14, "G")
    c.outline("N")
    return c


ICONS = {
    "build": build, "my_builds": builds, "schematics": schematics, "capture": capture, "queue": queue,
    "how_it_works": how, "materials": materials, "requirements": requirements, "back": back,
    "art_wheat": art_wheat, "art_cow": art_cow, "art_furnace": art_furnace, "art_hopper": art_hopper,
}

if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for name, fn in ICONS.items():
        fn().image().save(out / f"{name}.png")
    print(len(ICONS), "icons")
