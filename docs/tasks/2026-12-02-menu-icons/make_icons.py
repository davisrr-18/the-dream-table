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
    "o": (0x3A, 0x22, 0x16, 255),   # brown outline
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

    def outline_outside(self, c):
        """Outlines only the outer silhouette, so hollow line art keeps a clean inside."""
        seen, todo = set(), [(x, y) for x in range(self.n) for y in range(self.n) if x in (0, self.n - 1) or y in (0, self.n - 1)]
        while todo:
            x, y = todo.pop()
            if (x, y) in seen or not (0 <= x < self.n and 0 <= y < self.n) or self.g[y][x] != ".":
                continue
            seen.add((x, y))
            todo += [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
        edge = [(x, y) for x, y in seen if any(0 <= a < self.n and 0 <= b < self.n and self.g[b][a] != "."
                for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))]
        for x, y in edge:
            self.g[y][x] = c

    def image(self):
        im = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        for y in range(self.n):
            for x in range(self.n):
                col = PAL[self.g[y][x]]
                if col:
                    im.putpixel((x, y), col)
        return im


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


# ---- 24 by 24 icons for the home page's bigger buttons (drawn at their own size, never scaled) ----

def L():
    return Canvas(24)


def build_l():  # hammer, head up on the left, the handle leaving the middle of the head
    c = L()
    for k in range(13):
        c.px(8 + k, 10 + k, "T"); c.px(9 + k, 10 + k, "T"); c.px(10 + k, 10 + k, "t")
    for y in range(24):
        for x in range(24):
            u, v = x - y, x + y
            if -10 <= u <= 8 and 14 <= v <= 22:
                c.px(x, y, "W" if v <= 15 else "D" if v >= 21 else "G")
    c.outline("N")
    return c


def builds_l():  # a house in two pixel lines: brick roof, chimney, cream walls, wooden door, lit windows
    c = L()
    c.rect(16, 3, 18, 9, "R"); c.rect(18, 4, 18, 9, "r"); c.rect(15, 2, 19, 3, "r")
    c.rect(4, 12, 5, 21, "K"); c.rect(18, 12, 19, 21, "K"); c.rect(19, 12, 19, 21, "S")
    c.rect(4, 20, 19, 21, "K"); c.rect(4, 21, 19, 21, "S")
    for i in range(11):
        for x in (11 - i, 12 + i):
            c.px(x, 2 + i, "R"); c.px(x, 3 + i, "R"); c.px(x, 4 + i, "r")
    c.rect(10, 15, 13, 21, "t"); c.rect(11, 16, 12, 21, "T"); c.px(12, 18, "Y")
    for x in (7, 15):
        c.rect(x, 15, x + 1, 17, "Y"); c.px(x, 15, "W")
    c.outline_outside("o")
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


def log_layer(parts):
    """Draws parts on their own canvas and gives them a navy outline, so overlapping logs keep a clean edge."""
    c = L()
    parts(c)
    c.outline("N")
    return c


def stamp(base, layer):
    for y in range(base.n):
        for x in range(base.n):
            if layer.g[y][x] != ".":
                base.g[y][x] = layer.g[y][x]


def log_body(c, cx, cy, r, dx, dy):
    """The side of a log: a capsule from the sawn end at (cx, cy) back to (cx + dx, cy + dy), bark on top and shade below."""
    cells = set()
    steps = max(abs(dx), abs(dy)) * 2
    for k in range(steps + 1):
        bx, by = cx + dx * k / steps, cy + dy * k / steps
        for y in range(24):
            for x in range(24):
                if (x - bx) ** 2 + (y - by) ** 2 <= r * r:
                    cells.add((x, y))
    for (x, y) in cells:
        c.px(x, y, "t" if (x, y + 1) not in cells else "Y" if (x, y - 1) not in cells else "T")


def log_cap(c, cx, cy, r):
    """The sawn end facing the front."""
    c.disc(cx, cy, r, "t"); c.disc(cx, cy, r - 1, "K"); c.disc(cx, cy, r - 2.6, "T")


def materials_l():  # three logs: two below and one on top in the middle; the top one is drawn last so it sits in front of the others' bodies
    c = L()
    for (cx, cy) in ((6, 16.5), (15, 16.5), (10.5, 8.5)):
        stamp(c, log_layer(lambda cv, cx=cx, cy=cy: (log_body(cv, cx, cy, 4, 4, -4), log_cap(cv, cx, cy, 4))))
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


def builds():  # the same house for the 16 px tabs
    c = Canvas()
    c.rect(11, 2, 12, 6, "R"); c.rect(12, 3, 12, 6, "r")
    c.rect(3, 8, 3, 13, "K"); c.rect(12, 8, 12, 13, "S"); c.rect(3, 13, 12, 13, "K")
    for i in range(7):
        for x in (7 - i, 8 + i):
            c.px(x, 2 + i, "R"); c.px(x, 3 + i, "r")
    c.rect(6, 9, 9, 13, "t"); c.rect(7, 10, 8, 13, "T")
    c.px(4, 10, "Y"); c.px(11, 10, "Y")
    c.outline_outside("o")
    return c


ICONS = {
    "build": build, "my_builds": builds, "schematics": schematics,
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
    print(len(ICONS) + len(LARGE), "icons")
