"""Writes the 16x16 Sonic Bell item texture. Requires Pillow."""
from PIL import Image

PIX = [
    "................",
    "......kkkk......",
    ".....kwwwwk.....",
    "......kkkk......",
    ".....kggggk.....",
    "....kgyyyygk....",
    "....kgyyyygk....",
    "...kgyyyyyygk...",
    "...kgyyyyyygk...",
    "..kgyyyyyyyygk..",
    "..kgyyyyyyyygk..",
    ".kgggggggggggk..",
    ".kkkkkkkkkkkkk..",
    "......kkkk......",
    "......kddk......",
    ".......kk.......",
]
PAL = {'k': (20, 20, 24, 255), 'w': (235, 235, 240, 255), 'g': (150, 120, 20, 255),
       'y': (230, 190, 50, 255), 'd': (60, 60, 70, 255), '.': (0, 0, 0, 0)}
img = Image.new("RGBA", (16, 16))
for y, row in enumerate(PIX):
    for x, c in enumerate(row):
        img.putpixel((x, y), PAL[c])
img.save("src/main/resources/assets/venom/textures/items/sonic_bell.png")
