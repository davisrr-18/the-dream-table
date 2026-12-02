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
    def __init__(self, n=16):
        self.n = n
        self.g = [["."] * n for _ in range(n)]

    def px(self, x, y, c):
        if 0 <= x < self.n and 0 <= y < self.n:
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

    def disc(self, cx, cy, r, c):
        for y in range(self.n):
            for x in range(self.n):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    self.px(x, y, c)

    def circle(self, cx, cy, r, edge, fill):
        self.disc(cx, cy, r, fill)
        for y in range(self.n):
            for x in range(self.n):
                if self.g[y][x] == fill:
                    for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        if not (0 <= nx < self.n and 0 <= ny < self.n) or self.g[ny][nx] == ".":
                            self.g[y][x] = edge
                            break

    def outline(self, c="N"):
        """Adds a 1 px outline around every opaque pixel that touches empty space."""
        out = [row[:] for row in self.g]
        for y in range(self.n):
            for x in range(self.n):
                if self.g[y][x] == ".":
                    for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                        if 0 <= nx < self.n and 0 <= ny < self.n and self.g[ny][nx] not in (".", c):
                            out[y][x] = c
                            break
        self.g = out

    def image(self):
        im = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        for y in range(self.n):
            for x in range(self.n):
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


# ---- 24 by 24 icons for the home page's bigger buttons (drawn at their own size, never scaled) ----

def L():
    return Canvas(24)


def build_l():  # hammer, head up on the left, handle down to the right
    c = L()
    for k in range(13):
        c.px(9 + k, 9 + k, "T"); c.px(10 + k, 9 + k, "T"); c.px(11 + k, 9 + k, "t")
    for y in range(24):
        for x in range(24):
            u, v = x - y, x + y
            if -10 <= u <= 8 and 14 <= v <= 22:
                c.px(x, y, "W" if v <= 15 else "D" if v >= 21 else "G")
    c.outline("N")
    return c


def builds_l():  # cottage with a chimney
    c = L()
    c.rect(15, 2, 18, 10, "R"); c.rect(18, 2, 18, 10, "r"); c.rect(14, 1, 19, 2, "r")
    for y in range(4, 14):
        half = 1 + (y - 4) * 1.15
        x0, x1 = max(0, round(11.5 - half)), min(23, round(11.5 + half))
        c.rect(x0, y, x1, y, "E")
        c.px(x0, y, "R")
        if (y - 4) % 3 == 2:
            c.rect(x0 + 1, y, x1 - 1, y, "R")
    c.rect(1, 14, 22, 14, "r")
    c.rect(3, 15, 20, 22, "K")
    c.rect(19, 15, 20, 22, "S")
    c.rect(3, 15, 4, 22, "T"); c.rect(19, 15, 20, 22, "T"); c.rect(19, 15, 19, 22, "t")
    c.rect(3, 21, 20, 22, "D")
    for x in (5, 9, 13, 17):
        c.px(x, 21, "G")
    c.rect(10, 17, 13, 22, "T"); c.rect(11, 16, 12, 16, "T"); c.rect(10, 17, 10, 22, "t"); c.px(12, 19, "Y")
    for x0 in (5, 15):
        c.rect(x0, 17, x0 + 3, 20, "T")
        c.rect(x0 + 1, 18, x0 + 2, 19, "C"); c.px(x0 + 1, 18, "W")
    c.outline("N")
    return c


def schematics_l():  # rolled blueprint with a house plan
    c = L()
    c.rect(5, 4, 18, 19, "B")
    for x in (8, 11, 14):
        c.rect(x, 5, x, 18, "L")
    for y in (8, 11, 14):
        c.rect(6, y, 17, y, "L")
    c.rect(8, 11, 15, 11, "W"); c.rect(8, 16, 15, 16, "W"); c.rect(8, 11, 8, 16, "W"); c.rect(15, 11, 15, 16, "W")
    for i in range(5):
        c.px(7 + i, 10 - i, "W"); c.px(16 - i, 10 - i, "W")
    c.rect(11, 13, 12, 16, "W")
    for y0 in (1, 18):
        c.rect(2, y0, 21, y0 + 4, "K")
        c.rect(2, y0 + 4, 21, y0 + 4, "S")
        c.rect(2, y0, 2, y0 + 4, "S"); c.rect(21, y0, 21, y0 + 4, "S")
        c.rect(3, y0 + 1, 20, y0 + 1, "W")
    c.outline("N")
    return c


def capture_l():  # camera
    c = L()
    c.rect(5, 5, 9, 7, "D"); c.rect(14, 5, 19, 7, "Y"); c.rect(15, 5, 16, 5, "W")
    c.rect(2, 8, 21, 20, "G"); c.rect(2, 8, 21, 9, "W"); c.rect(2, 18, 21, 20, "D")
    c.rect(3, 11, 5, 12, "E")
    c.disc(12, 14, 6.3, "N"); c.disc(12, 14, 5.2, "D"); c.disc(12, 14, 4.2, "C"); c.disc(12, 14, 2.3, "B")
    c.px(10, 12, "W"); c.px(11, 12, "W"); c.px(10, 13, "W")
    c.outline("N")
    return c


DIGITS5 = {
    "1": (".X.", "XX.", ".X.", ".X.", "XXX"),
    "2": ("XX.", "..X", ".X.", "X..", "XXX"),
    "3": ("XX.", "..X", ".X.", "..X", "XX."),
}


def board_l():
    c = L()
    c.frame(3, 2, 20, 23, "N", "K")
    c.rect(8, 0, 15, 2, "N"); c.rect(9, 0, 14, 1, "G")
    return c


CHECK = ((0, 1), (0, 2), (1, 2), (1, 3), (2, 2), (2, 3), (3, 1), (3, 2), (4, 0), (4, 1))


def requirements_l():  # clipboard with checks, centered with room above and below
    c = board_l()
    top = 3 + (20 - (4 + 6 + 6)) // 2
    for i in range(3):
        y = top + i * 6
        for (dx, dy) in CHECK:
            c.px(6 + dx, y + dy, "P")
        c.rect(12, y + 1, 17, y + 2, "D")
    return c


def queue_l():  # the same clipboard, numbered
    c = board_l()
    top = 4
    for i, digit in enumerate("123"):
        y = top + i * 6
        for dy, row in enumerate(DIGITS5[digit]):
            for dx, ch in enumerate(row):
                if ch == "X":
                    c.px(6 + dx, y + dy, "N")
        c.rect(12, y + 2, 17, y + 3, "D")
    return c


def log_end(c, cx, cy):
    c.disc(cx, cy, 5.4, "t"); c.disc(cx, cy, 4.6, "T"); c.disc(cx, cy, 3.4, "K"); c.disc(cx, cy, 2.4, "Y"); c.disc(cx, cy, 1.2, "T")


def materials_l():  # three logs seen end on: two below, one on top in the middle
    c = L()
    log_end(c, 6.5, 16.5)
    log_end(c, 17.5, 16.5)
    log_end(c, 12, 7.5)
    c.outline("N")
    return c


def how_l():  # question mark badge
    c = L()
    c.circle(11.5, 11.5, 10.8, "N", "B")
    c.rows(7, [
        " XXXX ",
        "XX  XX",
        "XX  XX",
        "    XX",
        "   XX ",
        "  XX  ",
        "  XX  ",
        "      ",
        "  XX  ",
        "  XX  ",
    ], 9)
    for y in range(24):
        for x in range(24):
            if c.g[y][x] == "X":
                c.g[y][x] = "W"
    return c


def back_l():  # arrow pointing left
    c = L()
    c.rect(9, 9, 21, 14, "B"); c.rect(9, 9, 21, 10, "L")
    for x in range(2, 11):
        half = (x - 2) * 1.25
        for y in range(24):
            if abs(y - 11.5) <= half:
                c.px(x, y, "L" if y < 11.5 else "B")
    c.outline("N")
    return c


def gear_l():
    c = L()
    import math
    for k in range(8):
        a = math.radians(k * 45)
        c.disc(11.5 + 8.6 * math.cos(a), 11.5 + 8.6 * math.sin(a), 2.4, "G")
    c.disc(11.5, 11.5, 7.4, "G")
    for y in range(24):
        for x in range(24):
            d = ((x - 11.5) ** 2 + (y - 11.5) ** 2) ** 0.5
            if c.g[y][x] == "G" and d > 5.6 and x + y < 23:
                c.px(x, y, "W")
            elif c.g[y][x] == "G" and d > 5.6 and x + y > 23:
                c.px(x, y, "D")
    c.disc(11.5, 11.5, 3.6, "N"); c.disc(11.5, 11.5, 2.2, "D")
    c.outline("N")
    return c


def builds():  # house for the 16 px tabs
    c = Canvas()
    c.rect(10, 1, 11, 4, "R"); c.rect(10, 1, 11, 1, "r")
    for i, (x0, x1) in enumerate(((7, 8), (6, 9), (5, 10), (4, 11), (3, 12), (2, 13))):
        c.rect(x0, 2 + i, x1, 2 + i, "E")
        if i:
            c.px(x0, 2 + i, "R")
    c.rect(1, 8, 14, 8, "r")
    c.rect(3, 9, 12, 14, "K")
    c.rect(11, 9, 12, 14, "S")
    c.rect(3, 9, 3, 14, "T"); c.rect(12, 9, 12, 14, "T")
    c.rect(3, 14, 12, 14, "D")
    c.rect(7, 11, 8, 14, "T"); c.px(8, 12, "Y")
    for (x, y) in ((4, 10), (10, 10)):
        c.rect(x, y, x + 1, y + 1, "C"); c.px(x, y, "W")
    c.outline("N")
    return c


ICONS = {
    "build": build, "my_builds": builds, "schematics": schematics,
    "art_wheat": art_wheat, "art_cow": art_cow, "art_furnace": art_furnace, "art_hopper": art_hopper,
}

LARGE = {
    "build": build_l, "my_builds": builds_l, "schematics": schematics_l, "capture": capture_l, "queue": queue_l,
    "requirements": requirements_l, "materials": materials_l, "how_it_works": how_l, "back": back_l, "gear": gear_l,
}

if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for name, fn in ICONS.items():
        fn().image().save(out / f"{name}.png")
    for name, fn in LARGE.items():
        fn().image().save(out / f"{name}_l.png")
    print(len(ICONS), "icons")
