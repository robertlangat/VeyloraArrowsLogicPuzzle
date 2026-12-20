#!/usr/bin/env python3
"""Turns raw device captures (from the 'Instrumented tests and screenshots' workflow) into
Play Store promotional screenshots: 1080x1920 (9:16, within Play's 2:1 limit) with a caption.
Usage: python3 tools/branding/make_store_screenshots.py <captures_dir> [out_dir]
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONT = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "font", "poppins_bold.ttf")
FONT_REG = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "res", "font", "poppins_regular.ttf")
SCENES = [
    ("02_home.png", "Tap Smart. Think Ahead.", "Relaxing arrow puzzles that make you think"),
    ("05_expert_board.png", "1,000+ Solvable Puzzles", "Every level is verified by a solver"),
    ("06_expert_after_tap.png", "Plan Every Move", "Blocked arrows cost a heart. Think first!"),
    ("04_game_modes.png", "Five Ways to Play", "Classic, Daily, Relax, Expert and Endless"),
    ("08_daily_calendar.png", "A New Challenge Daily", "Build streaks and earn monthly trophies"),
    ("09_themes.png", "Make It Yours", "Unlock 10 beautiful themes"),
    ("10_achievements.png", "34 Achievements", "Collect trophies as you master the board"),
    ("07_relax_board.png", "Relax Mode", "Unlimited lives. No pressure."),
]
W, H = 1080, 1920


def gradient():
    img = Image.new("RGB", (W, H))
    a, b = (0x42, 0x63, 0xEB), (0x79, 0x50, 0xF2)
    px = img.load()
    for y in range(H):
        for x in range(0, W, 4):
            t = (x / W * 0.4 + y / H * 0.6)
            c = tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
            for dx in range(4):
                if x + dx < W:
                    px[x + dx, y] = c
    return img


def main():
    src = sys.argv[1]
    out = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), "..", "..", "branding", "screenshots")
    os.makedirs(out, exist_ok=True)
    bg = gradient()
    title_font = ImageFont.truetype(FONT, 72)
    sub_font = ImageFont.truetype(FONT_REG, 40)
    for i, (name, title, sub) in enumerate(SCENES, 1):
        path = os.path.join(src, name)
        if not os.path.exists(path):
            continue
        shot = Image.open(path).convert("RGB")
        # trim the status bar and gesture bar, keep the app content
        top, bottom = int(shot.height * 0.035), int(shot.height * 0.035)
        if name == "02_home.png":
            bottom = int(shot.height * 0.105)  # leave the (test) banner ad out of store art
        shot = shot.crop((0, top, shot.width, shot.height - bottom))
        scale = 1380 / shot.height
        shot = shot.resize((int(shot.width * scale), 1380), Image.LANCZOS)
        canvas = bg.copy()
        d = ImageDraw.Draw(canvas)
        d.text((W / 2, 150), title, font=title_font, fill="white", anchor="mm")
        d.text((W / 2, 240), sub, font=sub_font, fill=(235, 235, 255), anchor="mm")
        x = (W - shot.width) // 2
        y = 330
        radius = 48
        mask = Image.new("L", shot.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, shot.width, shot.height), radius, fill=255)
        shadow = Image.new("RGBA", (shot.width + 80, shot.height + 80), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).rounded_rectangle((40, 50, shot.width + 40, shot.height + 40), radius, fill=(10, 10, 40, 110))
        shadow = shadow.filter(ImageFilter.GaussianBlur(22))
        canvas.paste(shadow, (x - 40, y - 40), shadow)
        canvas.paste(shot, (x, y), mask)
        canvas.save(os.path.join(out, f"store_{i:02d}_{name.split('_', 1)[1]}"), optimize=False)
    print("Store screenshots written to", os.path.abspath(out))


if __name__ == "__main__":
    main()
