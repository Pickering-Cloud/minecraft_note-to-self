"""Draws the Remind Me! icon as 32x32 pixel art and saves scaled copies."""
import sys

from PIL import Image

out_dir = sys.argv[1]

# Palette
P = {
    ".": (0, 0, 0, 0),          # transparent
    "k": (33, 30, 45, 255),     # outline
    "B": (52, 101, 164, 255),   # cover
    "b": (36, 72, 122, 255),    # cover shade
    "L": (92, 145, 207, 255),   # cover highlight
    "W": (244, 238, 222, 255),  # pages
    "w": (205, 196, 176, 255),  # page shade
    "g": (150, 150, 160, 255),  # spiral rings
    "G": (215, 215, 225, 255),  # ring highlight
    "R": (205, 52, 52, 255),    # ribbon
    "r": (150, 32, 38, 255),    # ribbon shade
    "Y": (255, 205, 64, 255),   # badge
    "y": (214, 150, 28, 255),   # badge shade
    "l": (225, 225, 210, 255),  # label
    "s": (120, 120, 130, 255),  # label lines
}

ROWS = [
    "................................",
    "......................kkkkk.....",
    ".....................kYYYYYk....",
    "....................kYYYkYYYk...",
    "....................kYYYkYYYk...",
    "...kkkkkkkkkkkkkkkkkkYYYkYYyk...",
    "..kLLLLLLLLLLLLLLLLLkYYYkYYyk...",
    "..kLBBBBBBBBBBBBBBBBkYYYYYYyk...",
    "..gGBBBBBBBBBBBBBBBBkYYYkYYyk...",
    "..kkBBBBBBBBBBBBBBBBBkyyyyykW...",
    "..gGBBBBBBBBBBBBBBBBBBkkkkkkW...",
    "..kkBBBBlllllllllllBBBBBBBbkW...",
    "..gGBBBBlsssssssssslBBBBBBbkW...",
    "..kkBBBBlllllllllllBBBBBBBbkW...",
    "..gGBBBBlsssssssslllBBBBBBbkW...",
    "..kkBBBBlllllllllllBBBBBBBbkW...",
    "..gGBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..kkBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..gGBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..kkBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..gGBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..kkBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..gGBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..kkBBBBBBBBBBBBBBBBBBBBBBbkW...",
    "..gGBBBBBBBBBBBBBBBBBBBBBBbkw...",
    "..kkbbbbbbbbbbbbbbbbbbbbbbbkw...",
    "...kkkkkkkkkkkkkkkkkkkkkkkkkw...",
    "....wwwwwwwwwwwwwRRrwwwwwwwww...",
    ".................RRr............",
    ".................RRr............",
    ".................RkR............",
    "................................",
]


def draw():
    assert len(ROWS) == 32 and all(len(r) == 32 for r in ROWS), [len(r) for r in ROWS]
    img = Image.new("RGBA", (32, 32))
    for y, row in enumerate(ROWS):
        for x, ch in enumerate(row):
            img.putpixel((x, y), P[ch])
    return img


base = draw()
base.save(out_dir + "/icon-32.png")
for size in (128, 256, 512):
    base.resize((size, size), Image.NEAREST).save(out_dir + "/icon-%d.png" % size)
print("ok")
