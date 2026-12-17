"""Generate the sample supporting document used by the demo data and manual tests."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
TARGETS = [
    ROOT / "src" / "main" / "resources" / "seed" / "supporting-document.png",
    ROOT / "sample-data" / "supporting-document.png",
]

WIDTH, HEIGHT = 900, 1200
image = Image.new("RGB", (WIDTH, HEIGHT), "#f8f5ec")
draw = ImageDraw.Draw(image)

font_bold = "C:/Windows/Fonts/arialbd.ttf"
font_regular = "C:/Windows/Fonts/arial.ttf"
title_font = ImageFont.truetype(font_bold, 42)
subtitle_font = ImageFont.truetype(font_bold, 30)
body_font = ImageFont.truetype(font_regular, 24)
small_font = ImageFont.truetype(font_regular, 19)

draw.rectangle((40, 40, WIDTH - 40, HEIGHT - 40), outline="#1f3a5f", width=5)
draw.rectangle((62, 62, WIDTH - 62, HEIGHT - 62), outline="#b08d57", width=2)

draw.text((WIDTH / 2, 150), "CERTIFICATE", font=title_font, anchor="mm", fill="#1f3a5f")
draw.text((WIDTH / 2, 205), "OF PARTICIPATION", font=subtitle_font, anchor="mm", fill="#1f3a5f")
draw.line((280, 245, 620, 245), fill="#b08d57", width=3)

draw.text((WIDTH / 2, 330), "This certifies that", font=body_font, anchor="mm", fill="#333333")
draw.text((WIDTH / 2, 395), "Student Name", font=ImageFont.truetype(font_bold, 36), anchor="mm", fill="#111111")
draw.text((WIDTH / 2, 465), "has actively participated in the", font=body_font, anchor="mm", fill="#333333")
draw.text((WIDTH / 2, 520), "Campus Volunteer Service Programme", font=ImageFont.truetype(font_bold, 28),
          anchor="mm", fill="#111111")
draw.text((WIDTH / 2, 575), "and completed 12 hours of community service.", font=body_font, anchor="mm",
          fill="#333333")

for i, line in enumerate([
    "This document is a sample attachment for the Student Comprehensive",
    "Evaluation and Conduct Credit Management System demonstration.",
    "Replace it with a real certificate when testing a real submission.",
]):
    draw.text((WIDTH / 2, 670 + i * 38), line, font=small_font, anchor="mm", fill="#555555")

draw.line((150, 890, 420, 890), fill="#777777", width=2)
draw.text((285, 925), "Programme Coordinator", font=small_font, anchor="mm", fill="#444444")
draw.line((500, 890, 750, 890), fill="#777777", width=2)
draw.text((625, 925), "Date: 2026-11-20", font=small_font, anchor="mm", fill="#444444")

draw.ellipse((650, 990, 790, 1130), outline="#b08d57", width=4)
draw.text((720, 1050), "CAMPUS", font=small_font, anchor="mm", fill="#8b6d3f")
draw.text((720, 1078), "SERVICE", font=small_font, anchor="mm", fill="#8b6d3f")

for target in TARGETS:
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target, "PNG")
    print(f"Wrote {target}")
