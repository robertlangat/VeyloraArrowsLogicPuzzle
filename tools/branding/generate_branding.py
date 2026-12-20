#!/usr/bin/env python3
"""Renders Arrovexa raster branding: legacy launcher PNGs, Play Store icon and feature graphic.

The vector launcher icon (app/src/main/res/drawable/ic_launcher_*.xml) uses the same geometry:
a blocky letter A drawn as one U-shaped arrow plus a crossbar arrow, on a blue-to-purple gradient.
Usage: python3 tools/branding/generate_branding.py   (requires: pip install cairocffi)
"""
import math
import os
import cairocffi as cairo

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
OUT = os.path.join(ROOT, "branding")
BLUE = (0x42 / 255, 0x63 / 255, 0xEB / 255)
PURPLE = (0x79 / 255, 0x50 / 255, 0xF2 / 255)
INK = (0x10 / 255, 0x18 / 255, 0x28 / 255)


def gradient(ctx, x0, y0, x1, y1):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    g.add_color_stop_rgb(0, *BLUE)
    g.add_color_stop_rgb(1, *PURPLE)
    return g


def draw_a(ctx, color=(1, 1, 1), alpha=1.0):
    """Draws the logo glyph in the 108x108 adaptive-icon coordinate space."""
    ctx.save()
    ctx.set_source_rgba(*color, alpha)
    ctx.set_line_width(9)
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    # U-shaped arrow: up the left leg, across the top, down the right leg
    ctx.move_to(36, 80)
    ctx.line_to(36, 44)
    ctx.curve_to(36, 37, 41, 32, 48, 32)
    ctx.line_to(60, 32)
    ctx.curve_to(67, 32, 72, 37, 72, 44)
    ctx.line_to(72, 68)
    ctx.stroke()
    ctx.move_to(63, 66)
    ctx.line_to(81, 66)
    ctx.line_to(72, 81)
    ctx.close_path()
    ctx.fill()
    # crossbar arrow pointing right
    ctx.move_to(42, 58)
    ctx.line_to(54, 58)
    ctx.stroke()
    ctx.move_to(53, 50)
    ctx.line_to(66, 58)
    ctx.line_to(53, 66)
    ctx.close_path()
    ctx.fill()
    ctx.restore()


def icon(size, round_mask=False, path=None, full_bleed=False):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, size, size)
    ctx = cairo.Context(surf)
    if round_mask:
        ctx.arc(size / 2, size / 2, size / 2, 0, 2 * math.pi)
        ctx.clip()
    elif not full_bleed:
        r = size * 0.22
        ctx.new_path()
        ctx.arc(size - r, r, r, -math.pi / 2, 0)
        ctx.arc(size - r, size - r, r, 0, math.pi / 2)
        ctx.arc(r, size - r, r, math.pi / 2, math.pi)
        ctx.arc(r, r, r, math.pi, 3 * math.pi / 2)
        ctx.close_path()
        ctx.clip()
    ctx.set_source(gradient(ctx, 0, 0, size, size))
    ctx.paint()
    # soft highlight
    hl = cairo.RadialGradient(size * 0.3, size * 0.2, 0, size * 0.3, size * 0.2, size * 0.8)
    hl.add_color_stop_rgba(0, 1, 1, 1, 0.18)
    hl.add_color_stop_rgba(1, 1, 1, 1, 0)
    ctx.set_source(hl)
    ctx.paint()
    ctx.save()
    # legacy icons show the full 108 canvas scaled into the square; enlarge the glyph slightly
    scale = size / 108 * (1.25 if not full_bleed else 1.0)
    ctx.translate(size / 2, size / 2)
    ctx.scale(scale, scale)
    ctx.translate(-54, -56)
    draw_a(ctx)
    ctx.restore()
    if path:
        surf.write_to_png(path)
    return surf


def feature_graphic(path):
    w, h = 1024, 500
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h)
    ctx = cairo.Context(surf)
    ctx.set_source(gradient(ctx, 0, 0, w, h))
    ctx.paint()
    # decorative board of faint arrows on the right
    ctx.save()
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    cell = 46
    ox, oy = 600, 40
    shapes = [
        [(0, 0), (1, 0), (2, 0)], [(3, 0), (3, 1), (4, 1)], [(5, 0), (6, 0), (6, 1)], [(7, 0), (7, 1), (7, 2)],
        [(0, 1), (0, 2), (1, 2)], [(1, 1), (2, 1)], [(5, 1), (5, 2), (4, 2)], [(2, 2), (3, 2)], [(6, 2), (6, 3)],
        [(0, 3), (1, 3), (2, 3)], [(3, 3), (4, 3), (5, 3)], [(7, 3), (7, 4)], [(0, 4), (0, 5)], [(1, 4), (2, 4), (2, 5)],
        [(3, 4), (4, 4)], [(5, 4), (6, 4), (6, 5)], [(1, 5), (1, 6)], [(3, 5), (4, 5), (5, 5)], [(7, 5), (7, 6)],
        [(0, 6), (0, 7)], [(2, 6), (3, 6), (4, 6)], [(5, 6), (6, 6)], [(1, 7), (2, 7), (3, 7)], [(4, 7), (5, 7), (6, 7)],
    ]
    for i, s in enumerate(shapes):
        pts = [(ox + (x + 0.5) * cell, oy + (y + 0.5) * cell) for x, y in s]
        alpha = 0.22 + 0.5 * ((i * 37) % 10) / 10
        ctx.set_source_rgba(1, 1, 1, alpha)
        ctx.set_line_width(cell * 0.2)
        ctx.move_to(*pts[0])
        for p in pts[1:]:
            ctx.line_to(*p)
        ctx.stroke()
        (x0, y0), (x1, y1) = pts[-2], pts[-1]
        dx, dy = (x1 - x0) / cell, (y1 - y0) / cell
        tip = (x1 + dx * cell * 0.3, y1 + dy * cell * 0.3)
        base = (x1 - dx * cell * 0.05, y1 - dy * cell * 0.05)
        px, py = -dy, dx
        ctx.move_to(*tip)
        ctx.line_to(base[0] + px * cell * 0.27, base[1] + py * cell * 0.27)
        ctx.line_to(base[0] - px * cell * 0.27, base[1] - py * cell * 0.27)
        ctx.close_path()
        ctx.fill()
    ctx.restore()
    # logo tile
    ctx.save()
    ctx.translate(70, 120)
    tile = icon(170, full_bleed=False)
    ctx.set_source_rgba(0, 0, 0, 0.18)
    ctx.rectangle(6, 10, 170, 170)
    ctx.restore()
    ctx.set_source_surface(tile, 70, 165)
    ctx.paint()
    ctx.set_source_rgb(1, 1, 1)
    ctx.select_font_face("Poppins", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD)
    ctx.set_font_size(78)
    ctx.move_to(70, 130)
    ctx.show_text("Arrovexa")
    ctx.set_font_size(30)
    ctx.select_font_face("Poppins", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_NORMAL)
    ctx.move_to(265, 238)
    ctx.show_text("Arrow Tap Puzzle")
    ctx.set_font_size(24)
    ctx.set_source_rgba(1, 1, 1, 0.85)
    ctx.move_to(265, 286)
    ctx.show_text("Tap Smart. Think Ahead.")
    ctx.move_to(265, 318)
    ctx.show_text("Clear Every Arrow.")
    surf.write_to_png(path)


def main():
    os.makedirs(OUT, exist_ok=True)
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, px in densities.items():
        d = os.path.join(RES, "mipmap-" + name)
        os.makedirs(d, exist_ok=True)
        icon(px, path=os.path.join(d, "ic_launcher.png"))
        icon(px, round_mask=True, path=os.path.join(d, "ic_launcher_round.png"))
    icon(512, full_bleed=True, path=os.path.join(OUT, "play_store_icon_512.png"))
    feature_graphic(os.path.join(OUT, "feature_graphic_1024x500.png"))
    print("Branding written to", OUT)


if __name__ == "__main__":
    main()
