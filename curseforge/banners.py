import os, random
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "gifs")
os.makedirs(OUT, exist_ok=True)
FONT = "/home/davisr/.local/share/fonts/JetBrainsMono/fonts/ttf/JetBrainsMonoNL-ExtraBold.ttf"
W, H, S, N = 200, 28, 4, 24  # low-res canvas, upscaled for a pixel look

for name, title in [("how-it-works", "HOW IT WORKS"), ("features", "FEATURES"),
                    ("faq", "FAQ"), ("requirements", "REQUIREMENTS")]:
    random.seed(name)
    stars = [(random.randrange(4, W - 4), random.randrange(4, H - 4), random.randrange(N)) for _ in range(22)]
    font = ImageFont.truetype(FONT, 15)
    frames = []
    for f in range(N):
        # colors from screen/ui/Theme.java
        blue, navy, cream, shade, cyan = (43, 109, 167), (6, 39, 79), (244, 236, 223), (221, 211, 192), (56, 190, 251)
        im = Image.new("RGB", (W, H), cream)
        d = ImageDraw.Draw(im)
        d.fontmode = "1"
        d.rectangle([0, 0, W - 1, H - 1], outline=navy)
        d.rectangle([3, 3, W - 4, H - 4], fill=blue, outline=navy)
        d.line([2, H - 3, W - 3, H - 3], fill=shade)
        for x, y, p in stars:
            a = (f + p) % N
            if a < 6 and 5 <= x < W - 5 and 5 <= y < H - 5:
                d.point((x, y), (201, 221, 238))
                if a in (2, 3):
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        d.point((x + dx, y + dy), cyan)
        box = d.textbbox((0, 0), title, font=font)
        x, y = (W - box[2] - box[0]) // 2, (H - box[3] - box[1]) // 2
        d.text((x + 1, y + 1), title, font=font, fill=navy)
        d.text((x, y), title, font=font, fill=(255, 255, 255))
        sweep = f * (W + 40) // N - 20
        px = im.load()
        for yy in range(y, H - 4):
            for xx in range(W):
                if px[xx, yy] == (255, 255, 255) and 0 <= xx - sweep + yy // 2 < 10:
                    px[xx, yy] = cyan
        frames.append(im.resize((W * S, H * S), Image.NEAREST))
    path = f"{OUT}/{name}.gif"
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=90, loop=0)
    assert Image.open(path).n_frames > 1
    print(path, os.path.getsize(path))
