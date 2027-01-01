"""Render the original Xaero Claims icon.

The artwork is built procedurally with Pillow + NumPy, so it can be regenerated
and recoloured without any external assets. It is drawn at 2048px and then
supersampled to a 1024px master plus platform/mod sizes.

Usage: python make_icon.py
"""

from __future__ import annotations

import math
import os

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

BASE = 1024
S = 2
W = BASE * S
HERE = os.path.dirname(os.path.abspath(__file__))


def px(v: float) -> int:
    return int(round(v * S))


def pxy(x: float, y: float) -> tuple[int, int]:
    return (px(x), px(y))


def solid_polygon(img: Image.Image, pts: list[tuple[int, int]], fill: tuple[int, int, int, int]) -> None:
    ImageDraw.Draw(img).polygon([(int(round(x)), int(round(y))) for x, y in pts], fill=fill)


def fill_gradient_polygon(
    img: Image.Image,
    pts: list[tuple[int, int]],
    top_rgb: tuple[int, int, int],
    bottom_rgb: tuple[int, int, int],
    alpha: int = 255,
) -> None:
    xs = [p[0] for p in pts]
    ys = [p[1] for p in pts]
    x0 = max(0, int(math.floor(min(xs))) - 2)
    y0 = max(0, int(math.floor(min(ys))) - 2)
    x1 = min(W, int(math.ceil(max(xs))) + 2)
    y1 = min(W, int(math.ceil(max(ys))) + 2)
    w, h = x1 - x0, y1 - y0
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).polygon(
        [(int(round(x - x0)), int(round(y - y0))) for x, y in pts], fill=255
    )
    t = np.linspace(0.0, 1.0, h, dtype=np.float32)[:, None, None]
    col = np.array(top_rgb, np.float32) * (1.0 - t) + np.array(bottom_rgb, np.float32) * t
    col = np.repeat(col, w, axis=1)
    arr = np.empty((h, w, 4), np.uint8)
    arr[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    arr[..., 3] = alpha
    layer = Image.fromarray(arr, "RGBA")
    layer.putalpha(ImageChops.multiply(layer.getchannel("A"), mask))
    img.alpha_composite(layer, (x0, y0))


def add_glow(
    img: Image.Image,
    bbox: tuple[float, float, float, float],
    color: tuple[int, int, int],
    blur: float,
    alpha: int,
) -> None:
    """Add a soft radial glow. bbox/blur use 1024px design coordinates."""
    b = [px(v) for v in bbox]
    radius = px(blur)
    pad = radius * 3
    x0 = max(0, b[0] - pad)
    y0 = max(0, b[1] - pad)
    x1 = min(W, b[2] + pad)
    y1 = min(W, b[3] + pad)
    layer = Image.new("RGBA", (x1 - x0, y1 - y0), (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse(
        [b[0] - x0, b[1] - y0, b[2] - x0, b[3] - y0],
        fill=(*color, alpha),
    )
    layer = layer.filter(ImageFilter.GaussianBlur(radius))
    img.alpha_composite(layer, (x0, y0))


def build_icon() -> Image.Image:
    # --- Rounded square silhouette -------------------------------------
    card_mask = Image.new("L", (W, W), 0)
    ImageDraw.Draw(card_mask).rounded_rectangle(
        [px(20), px(20), px(1004), px(1004)], radius=px(200), fill=255
    )

    # --- Deep navy gradient with a teal centre light --------------------
    yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
    u = xx / (W - 1)
    v = yy / (W - 1)
    t = np.clip(0.58 * v + 0.22 * u, 0.0, 1.0)[..., None]
    c0 = np.array([13, 38, 56], np.float32)
    c1 = np.array([4, 12, 21], np.float32)
    arr = c0 * (1.0 - t) + c1 * t
    glow = np.exp(-(((u - 0.50) / 0.36) ** 2 + ((v - 0.49) / 0.34) ** 2) * 1.5)
    arr += glow[..., None] * np.array([10, 54, 52], np.float32)
    corner = np.exp(-(((u - 0.12) / 0.36) ** 2 + ((v - 0.08) / 0.28) ** 2))
    arr += corner[..., None] * np.array([8, 22, 28], np.float32)
    vignette = np.clip(1.0 - 0.42 * ((u - 0.5) ** 2 + (v - 0.5) ** 2), 0.55, 1.0)
    arr *= vignette[..., None]
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    img.putalpha(card_mask)

    # --- Faint blueprint grid -------------------------------------------
    grid = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grid)
    for g in range(40, 1000, 48):
        gd.line([(px(g), 0), (px(g), W)], fill=(102, 194, 218, 17), width=px(1.3))
        gd.line([(0, px(g)), (W, px(g))], fill=(102, 194, 218, 17), width=px(1.3))
    grid.putalpha(ImageChops.multiply(grid.getchannel("A"), card_mask))
    img = Image.alpha_composite(img, grid)

    # --- Inner rim --------------------------------------------------------
    rim = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rim)
    rd.rounded_rectangle(
        [px(27), px(27), px(997), px(997)],
        radius=px(193),
        outline=(105, 190, 210, 80),
        width=px(2.5),
    )
    rd.rounded_rectangle(
        [px(36), px(36), px(988), px(988)],
        radius=px(184),
        outline=(4, 15, 24, 150),
        width=px(5),
    )
    img = Image.alpha_composite(img, rim)

    # --- Ambient lighting behind map and pin ----------------------------
    add_glow(img, (190, 360, 834, 810), (26, 203, 150), 80, 42)
    add_glow(img, (198, 690, 826, 802), (0, 0, 0), 40, 180)
    add_glow(img, (358, 286, 666, 620), (255, 183, 60), 58, 46)

    # --- Isometric 4x4 chunk map ----------------------------------------
    A = px(100)
    B = px(50)
    X0 = W // 2
    Y0 = px(380)

    def corners(i: int, j: int, dy: int = 0) -> tuple[tuple[int, int], tuple[int, int], tuple[int, int], tuple[int, int]]:
        top = (X0 + (i - j) * A, Y0 + (i + j) * B + dy)
        right = (X0 + (i - j + 1) * A, Y0 + (i + j + 1) * B + dy)
        bottom = (X0 + (i - j) * A, Y0 + (i + j + 2) * B + dy)
        left = (X0 + (i - j - 1) * A, Y0 + (i + j + 1) * B + dy)
        return top, right, bottom, left

    claimed = {(1, 1), (2, 1), (1, 2), (2, 2)}

    # Unclaimed outer chunks: dark blue-teal block tiles.
    for i, j in sorted(((i, j) for i in range(4) for j in range(4) if (i, j) not in claimed), key=lambda c: (c[0] + c[1], c[0])):
        top, right, bottom, left = corners(i, j)
        thick = px(12)
        solid_polygon(img, [left, bottom, (bottom[0], bottom[1] + thick), (left[0], left[1] + thick)], (8, 36, 49, 255))
        solid_polygon(img, [bottom, right, (right[0], right[1] + thick), (bottom[0], bottom[1] + thick)], (5, 26, 37, 255))
        if (i + j) % 2 == 0:
            fill_gradient_polygon(img, [top, right, bottom, left], (31, 98, 112), (14, 56, 73))
        else:
            fill_gradient_polygon(img, [top, right, bottom, left], (25, 86, 101), (12, 48, 64))
        d = ImageDraw.Draw(img)
        d.line([left, top, right, bottom, left], fill=(4, 22, 31, 255), width=px(3.2), joint="curve")
        d.line([left, top], fill=(72, 138, 151, 255), width=px(2.4))
        d.line([top, right], fill=(43, 98, 113, 255), width=px(2.0))

    # Warm aura around the claimed plateau.
    add_glow(img, (292, 436, 732, 704), (255, 184, 61), 44, 76)

    # Claimed 2x2 plateau: raised gold-rimmed emerald territory.
    dy = -px(14)
    top, right, bottom, left = corners(1, 1, dy)
    # The 2x2 union has corners at cell (1,1).top, cell (2,1).right, cell (2,2).bottom, cell (1,2).left.
    top = (X0, Y0 + 2 * B + dy)
    right = (X0 + 2 * A, Y0 + 4 * B + dy)
    bottom = (X0, Y0 + 6 * B + dy)
    left = (X0 - 2 * A, Y0 + 4 * B + dy)
    thick = px(28)
    fill_gradient_polygon(
        img,
        [left, bottom, (bottom[0], bottom[1] + thick), (left[0], left[1] + thick)],
        (204, 135, 24),
        (126, 73, 9),
    )
    fill_gradient_polygon(
        img,
        [bottom, right, (right[0], right[1] + thick), (bottom[0], bottom[1] + thick)],
        (150, 91, 13),
        (82, 46, 6),
    )
    d = ImageDraw.Draw(img)
    d.line(
        [(left[0], left[1] + thick), (bottom[0], bottom[1] + thick), (right[0], right[1] + thick)],
        fill=(61, 34, 5, 255),
        width=px(5),
        joint="curve",
    )
    fill_gradient_polygon(img, [top, right, bottom, left], (54, 234, 166), (14, 140, 103))

    # Inner chunk seams on the claimed plateau.
    for i, j in sorted(claimed, key=lambda c: (c[0] + c[1], c[0])):
        ct, cr, cb, cl = corners(i, j, dy)
        ImageDraw.Draw(img).line([cl, ct, cr, cb, cl], fill=(7, 100, 77, 255), width=px(4), joint="curve")

    # Soft light catching the upper emerald edges.
    hl = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hl)
    hd.line(
        [(left[0] + px(28), left[1] + px(13)), (top[0], top[1] + px(20)), (right[0] - px(28), right[1] + px(13))],
        fill=(176, 255, 226, 125),
        width=px(3.5),
        joint="curve",
    )
    if hl.getbbox():
        img = Image.alpha_composite(img, hl)

    # Dark under-stroke + luminous gold claim border.
    d = ImageDraw.Draw(img)
    d.line([left, top, right, bottom, left], fill=(56, 33, 5, 255), width=px(24), joint="curve")
    d.line([left, top, right, bottom, left], fill=(255, 209, 85, 255), width=px(16), joint="curve")
    d.line([left, top, right], fill=(255, 244, 178, 255), width=px(4), joint="curve")

    # --- Golden colony location pin with crown ---------------------------
    cx = px(512)
    cy = px(410)
    R = px(102)
    tip_y = px(600)
    d_tip = tip_y - cy
    ratio = R / d_tip
    phi = math.asin(ratio)
    angles = np.linspace(math.pi - phi, 2 * math.pi + phi, 160)
    body = [(cx + R * math.cos(a), cy + R * math.sin(a)) for a in angles]
    body.append((cx, tip_y))

    x0 = cx - R - px(34)
    y0 = cy - R - px(34)
    x1 = cx + R + px(34)
    y1 = tip_y + px(38)
    lw, lh = x1 - x0, y1 - y0

    def local(points: list[tuple[float, float]]) -> list[tuple[int, int]]:
        return [(int(round(x - x0)), int(round(y - y0))) for x, y in points]

    pin = Image.new("RGBA", (lw, lh), (0, 0, 0, 0))
    pb = local(body)
    # Extruded side for a tactile 3D pin.
    ext = [(x, y + px(13)) for x, y in pb]
    pd = ImageDraw.Draw(pin)
    pd.polygon(ext, fill=(86, 50, 7, 255))
    pd.line(ext + [ext[0]], fill=(45, 25, 4, 255), width=px(8), joint="curve")

    # Gold gradient fill using the pin silhouette as a mask.
    pin_mask = Image.new("L", (lw, lh), 0)
    ImageDraw.Draw(pin_mask).polygon(pb, fill=255)
    tgrad = np.linspace(0.0, 1.0, lh, dtype=np.float32)[:, None, None]
    grad = np.array([255, 246, 188], np.float32) * (1.0 - tgrad) + np.array([233, 143, 22], np.float32) * tgrad
    grad = np.repeat(grad, lw, axis=1)
    garr = np.empty((lh, lw, 4), np.uint8)
    garr[..., :3] = np.clip(grad, 0, 255).astype(np.uint8)
    garr[..., 3] = 255
    gl = Image.fromarray(garr, "RGBA")
    gl.putalpha(pin_mask)
    pin = Image.alpha_composite(pin, gl)

    pd = ImageDraw.Draw(pin)
    pd.line(pb + [pb[0]], fill=(62, 35, 5, 255), width=px(9), joint="curve")

    # Glossy highlight on the upper-left shoulder.
    hl_layer = Image.new("RGBA", (lw, lh), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hl_layer)
    aa = np.linspace(math.radians(202), math.radians(249), 24)
    arc = [(cx + (R - px(21)) * math.cos(a) - x0, cy + (R - px(21)) * math.sin(a) - y0) for a in aa]
    hd.line(arc, fill=(255, 255, 247, 130), width=px(9), joint="curve")
    pin = Image.alpha_composite(pin, hl_layer)

    # Dark medallion with a bright ring and a crown emblem.
    pd = ImageDraw.Draw(pin)
    mx, my = cx - x0, cy - y0
    pd.ellipse([mx - px(71), my - px(71), mx + px(71), my + px(71)], fill=(255, 227, 136, 255))
    pd.ellipse([mx - px(63), my - px(63), mx + px(63), my + px(63)], fill=(13, 45, 59, 255))
    pd.ellipse([mx - px(58), my - px(58), mx + px(58), my + px(58)], fill=(7, 29, 42, 255))

    crown_base = [(479, 435), (469, 394), (494, 414), (512, 383), (530, 414), (555, 394), (545, 435)]
    crown = local([pxy(x, y) for x, y in crown_base])
    crown_mask = Image.new("L", (lw, lh), 0)
    ImageDraw.Draw(crown_mask).polygon(crown, fill=255)
    ct = np.linspace(0.0, 1.0, lh, dtype=np.float32)[:, None, None]
    cgrad = np.array([255, 251, 225], np.float32) * (1.0 - ct) + np.array([255, 203, 83], np.float32) * ct
    cgrad = np.repeat(cgrad, lw, axis=1)
    carr = np.empty((lh, lw, 4), np.uint8)
    carr[..., :3] = np.clip(cgrad, 0, 255).astype(np.uint8)
    carr[..., 3] = 255
    cl = Image.fromarray(carr, "RGBA")
    cl.putalpha(crown_mask)
    pin = Image.alpha_composite(pin, cl)

    pd = ImageDraw.Draw(pin)
    pd.line(crown + [crown[0]], fill=(91, 52, 7, 255), width=px(4.5), joint="curve")
    # Crown band.
    bx0, by0 = px(479) - x0, px(434) - y0
    bx1, by1 = px(545) - x0, px(444) - y0
    pd.rounded_rectangle([bx0, by0, bx1, by1], radius=px(4), fill=(255, 217, 103, 255), outline=(91, 52, 7, 255), width=px(4))

    img.alpha_composite(pin, (x0, y0))

    # --- Small glints for extra polish ----------------------------------
    add_glow(img, (634, 306, 694, 366), (255, 208, 92), 22, 135)
    star = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    sd = ImageDraw.Draw(star)
    scx, scy = px(664), px(336)
    outer, inner = px(25), px(6)
    sd.polygon(
        [
            (scx, scy - outer),
            (scx + inner, scy - inner),
            (scx + outer, scy),
            (scx + inner, scy + inner),
            (scx, scy + outer),
            (scx - inner, scy + inner),
            (scx - outer, scy),
            (scx - inner, scy - inner),
        ],
        fill=(255, 246, 202, 235),
    )
    img = Image.alpha_composite(img, star)

    add_glow(img, (342, 314, 386, 358), (100, 231, 214), 18, 115)
    dot = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    ImageDraw.Draw(dot).ellipse(
        [px(359), px(331), px(369), px(341)], fill=(146, 244, 228, 220)
    )
    img = Image.alpha_composite(img, dot)

    # Keep transparent rounded corners.
    img.putalpha(ImageChops.darker(img.getchannel("A"), card_mask))

    # Supersample down.
    return img.resize((BASE, BASE), Image.Resampling.LANCZOS)


def main() -> None:
    master = build_icon()
    sizes = {
        "xaeroclaims-icon-1024.png": 1024,
        "xaeroclaims-icon-512.png": 512,
        "xaeroclaims-icon-256.png": 256,
        "xaeroclaims-icon-128.png": 128,
        "xaeroclaims-icon-64.png": 64,
    }
    for name, size in sizes.items():
        out = master.resize((size, size), Image.Resampling.LANCZOS) if size != BASE else master
        out.save(os.path.join(HERE, name), optimize=True)
        print(name, out.size, os.path.getsize(os.path.join(HERE, name)), "bytes")


if __name__ == "__main__":
    main()
