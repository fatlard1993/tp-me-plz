#!/usr/bin/env python3
"""Generate TP Me Plz's mod menu icon: the picture menu, a teleport going off.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow,
the same script generated art approach as the rest of the suite. Deterministic:
re-running produces identical bytes. Source pixels are read straight out of the
vanilla Minecraft jar and scaled nearest neighbour, never smoothed.

Usage: python3 generate_icon.py [path/to/minecraft.jar]
"""

import glob
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/tp-me-plz/icon.png")

CLEAR = (0, 0, 0, 0)
_JAR = None


def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                row.append((out[i], out[i], out[i], 255))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def scale(pixels, n):
    """Nearest neighbour only: these are pixel textures, never smooth them."""
    return [[px for px in row for _ in range(n)] for row in pixels for _ in range(n)]


SIZE = 128
GROUND = (28, 31, 42, 255)
INK = (14, 15, 22, 255)
ENDER = (246, 164, 255)


def blank(w, h, px=CLEAR):
    return [[px] * w for _ in range(h)]


def crop(pixels, left, top, w, h):
    return [row[left:left + w] for row in pixels[top:top + h]]


def rotate_ccw(pixels):
    h, w = len(pixels), len(pixels[0])
    return [[pixels[y][w - 1 - x] for y in range(h)] for x in range(w)]


def tint(pixels, rgb, factor=1.0):
    return [[(min(255, int(p[0] * rgb[0] / 255 * factor)),
              min(255, int(p[1] * rgb[1] / 255 * factor)),
              min(255, int(p[2] * rgb[2] / 255 * factor)), p[3]) for p in row]
            for row in pixels]


def paste(canvas, sprite, left, top):
    """Lay opaque pixels over the canvas; textures are cut-out, so alpha is all or nothing."""
    for y, row in enumerate(sprite):
        for x, px in enumerate(row):
            cy, cx = top + y, left + x
            if px[3] > 127 and 0 <= cy < len(canvas) and 0 <= cx < len(canvas[0]):
                canvas[cy][cx] = px[:3] + (255,)


def outline(sprite, px=INK):
    """A 1px ring round the opaque pixels, so a subject never melts into its ground."""
    h, w = len(sprite), len(sprite[0])
    out = blank(w + 2, h + 2)
    for y in range(h):
        for x in range(w):
            if sprite[y][x][3] > 127:
                for dy in (-1, 0, 1):
                    for dx in (-1, 0, 1):
                        out[y + 1 + dy][x + 1 + dx] = px
    paste(out, sprite, 1, 1)
    return out


def tile(w, h, highlighted=False):
    """A menu tile: the vanilla button, nine-sliced at 2x the way the GUI scales it."""
    name = "button_highlighted" if highlighted else "button"
    src = vanilla("gui/sprites/widget/%s.png" % name)
    sw, sh, b = len(src[0]), len(src), 3
    k = 2
    cw, ch = w // k, h // k
    small = blank(cw, ch)
    for y in range(ch):
        if y < b:
            sy = y
        elif y >= ch - b:
            sy = sh - (ch - y)
        else:
            sy = b + (y - b) % (sh - 2 * b)
        for x in range(cw):
            if x < b:
                sx = x
            elif x >= cw - b:
                sx = sw - (cw - x)
            else:
                sx = b + (x - b) % (sw - 2 * b)
            small[y][x] = src[sy][sx]
    return scale(small, k)


def face(skin):
    """A player's face as the menu shows it: the head's front with the hat layer over it."""
    tex = vanilla("entity/player/wide/%s.png" % skin)
    head = crop(tex, 8, 8, 8, 8)
    paste(head, crop(tex, 40, 8, 8, 8), 0, 0)
    return head


def bed():
    """A bed in three-quarter view out of its block faces: the top, head to the left,
    over the near side with the pillow's edge and the legs."""
    top = [a + b for a, b in zip(rotate_ccw(vanilla("block/red_bed_head_up.png")),
                                 rotate_ccw(vanilla("block/red_bed_foot_up.png")))]
    side = [a + b for a, b in zip(crop(vanilla("block/red_bed_head_west.png"), 0, 9, 16, 7),
                                  crop(vanilla("block/red_bed_foot_west.png"), 0, 9, 16, 7))]
    return top + side


def sparks(canvas, spots, k):
    """Ender sparkle: the vanilla generic particle frames, which the portal particle
    uses, tinted a light magenta so they glint on the grey tile."""
    for frame, x, y in spots:
        p = tint(vanilla("particle/generic_%d.png" % frame), ENDER)
        paste(canvas, scale(p, k), x, y)


def centre(canvas, sprite, cx, cy):
    paste(canvas, sprite, cx - len(sprite[0]) // 2, cy - len(sprite) // 2)


def comp_dialog():
    """A wide place tile on top, picked and going off, two face tiles below."""
    c = blank(SIZE, SIZE, GROUND)
    paste(c, tile(124, 62, highlighted=True), 2, 2)
    centre(c, outline(scale(bed(), 2)), 64, 33)
    for x, skin in ((2, "steve"), (68, "alex")):
        paste(c, tile(58, 58), x, 68)
        centre(c, outline(scale(face(skin), 5)), x + 29, 97)
    sparks(c, [(3, 12, 8), (4, 100, 6), (2, 104, 34), (1, 14, 36)], 2)
    return c


def build_icon():
    """The menu itself, mid-pick: the Home tile (a bed) highlighted, with the ender
    particles of a teleport going off round it, and players' faces below it, the way
    places sit above people in the dialog. Pick a picture, and away you go."""
    return comp_dialog()


if __name__ == "__main__":
    icon = build_icon()
    assert len(icon) == 128 and len(icon[0]) == 128, "mod menu icons are 128x128"
    write_png(OUT, icon)
