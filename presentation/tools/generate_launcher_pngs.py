#!/usr/bin/env python3
"""Regenerate legacy mipmap/ic_launcher.png and Play Store icon from piste 8a SVG."""
import io
from pathlib import Path

import cairosvg
from PIL import Image

REPO = Path(__file__).resolve().parents[2]
RES = REPO / "presentation/src/main/res"
PLAY_ICON = REPO / "fastlane/metadata/android/en-US/images/icon.png"

PATH_N = (
    "M 41 70.5 L 41 46.5 A 9 9 0 0 1 50 37.5 L 58 37.5 "
    "A 9 9 0 0 1 67 46.5 L 67 70.5"
)
BG = "#ECEBE6"
INK = "#1A1A18"
ACCENT = "#E8541E"


def svg_markup(stroke: str, dot: str, background: bool = True) -> str:
    bg = f'<rect width="108" height="108" fill="{BG}"/>' if background else ""
    dot_el = f'<circle cx="75.5" cy="38.5" r="4.5" fill="{dot}"/>' if dot else ""
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">'
        f"{bg}"
        f'<path d="{PATH_N}" fill="none" stroke="{stroke}" stroke-width="11" '
        f'stroke-linecap="round" stroke-linejoin="round"/>'
        f"{dot_el}"
        f"</svg>"
    )


def render(svg: str, size: int) -> Image.Image:
    data = cairosvg.svg2png(bytestring=svg.encode(), output_width=size, output_height=size)
    return Image.open(io.BytesIO(data))


def main() -> None:
    launcher_sizes = {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }
    composite = svg_markup(INK, ACCENT)
    for density, px in launcher_sizes.items():
        out = RES / f"mipmap-{density}/ic_launcher.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        render(composite, px).save(out)
        print("wrote", out)

    PLAY_ICON.parent.mkdir(parents=True, exist_ok=True)
    render(composite, 512).save(PLAY_ICON)
    print("wrote", PLAY_ICON)


if __name__ == "__main__":
    main()