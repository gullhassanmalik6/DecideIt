"""Convert downloaded Lucide SVGs into Android VectorDrawables."""

from __future__ import annotations

import math
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app" / "src" / "main" / "assets" / "icons" / "lucide"
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable"

MAPPING = {
    "house": "ic_nav_home",
    "layers": "ic_nav_wheels",
    "layout-grid": "ic_nav_tools",
    "clock-3": "ic_nav_history",
    "settings": "ic_settings",
    "plus": "ic_plus",
    "search": "ic_search",
    "share-2": "ic_share",
    "trash": "ic_delete",
    "copy": "ic_copy",
    "pencil": "ic_edit",
    "ellipsis": "ic_more",
    "x": "ic_close",
    "chevron-left": "ic_back",
    "chevron-up": "ic_arrow_up",
    "chevron-down": "ic_arrow_down",
    "rotate-cw": "ic_spin",
    "star": "ic_star",
    "coins": "ic_tool_coin",
    "dice-5": "ic_tool_dice",
    "dices": "ic_dice",
    "hash": "ic_tool_number",
    "circle-dot": "ic_tool_yesno",
    "users": "ic_tool_names",
    "shuffle": "ic_tool_teams",
    "hand": "ic_tool_finger",
    "check": "ic_check",
    "sparkles": "ic_templates",
    "sliders-horizontal": "ic_customize",
    "list-plus": "ic_bulk",
    "rotate-ccw": "ic_undo",
    "eraser": "ic_clear",
    "badge-check": "ic_accept",
}

NS = {"svg": "http://www.w3.org/2000/svg"}


def local(tag: str) -> str:
    return tag.split("}", 1)[-1]


def circle_path(cx: float, cy: float, r: float) -> str:
    return (
        f"M{cx - r},{cy} "
        f"a{r},{r} 0 1,0 {r * 2},0 "
        f"a{r},{r} 0 1,0 {-r * 2},0"
    )


def rect_path(x: float, y: float, w: float, h: float, rx: float, ry: float) -> str:
    rx = min(rx, w / 2)
    ry = min(ry if ry else rx, h / 2)
    if rx <= 0 and ry <= 0:
        return f"M{x},{y} h{w} v{h} h{-w} z"
    return (
        f"M{x + rx},{y} h{w - 2 * rx} "
        f"a{rx},{ry} 0 0 1 {rx},{ry} "
        f"v{h - 2 * ry} "
        f"a{rx},{ry} 0 0 1 {-rx},{ry} "
        f"h{-(w - 2 * rx)} "
        f"a{rx},{ry} 0 0 1 {-rx},{-ry} "
        f"v{-(h - 2 * ry)} "
        f"a{rx},{ry} 0 0 1 {rx},{-ry} z"
    )


def points_path(points: str, close: bool) -> str:
    nums = [float(n) for n in re.findall(r"[-+]?\d*\.?\d+", points)]
    if len(nums) < 4:
        return ""
    parts = [f"M{nums[0]},{nums[1]}"]
    for i in range(2, len(nums), 2):
        parts.append(f"L{nums[i]},{nums[i + 1]}")
    if close:
        parts.append("z")
    return " ".join(parts)


def element_paths(element: ET.Element) -> list[str]:
    tag = local(element.tag)
    if tag == "path":
        d = element.attrib.get("d", "").strip()
        return [d] if d else []
    if tag == "circle":
        return [
            circle_path(
                float(element.attrib.get("cx", 0)),
                float(element.attrib.get("cy", 0)),
                float(element.attrib.get("r", 0)),
            )
        ]
    if tag == "ellipse":
        cx = float(element.attrib.get("cx", 0))
        cy = float(element.attrib.get("cy", 0))
        rx = float(element.attrib.get("rx", 0))
        ry = float(element.attrib.get("ry", 0))
        return [
            f"M{cx - rx},{cy} a{rx},{ry} 0 1,0 {rx * 2},0 a{rx},{ry} 0 1,0 {-rx * 2},0"
        ]
    if tag == "line":
        return [
            "M{0},{1} L{2},{3}".format(
                element.attrib.get("x1", 0),
                element.attrib.get("y1", 0),
                element.attrib.get("x2", 0),
                element.attrib.get("y2", 0),
            )
        ]
    if tag == "rect":
        return [
            rect_path(
                float(element.attrib.get("x", 0)),
                float(element.attrib.get("y", 0)),
                float(element.attrib.get("width", 0)),
                float(element.attrib.get("height", 0)),
                float(element.attrib.get("rx", 0)),
                float(element.attrib.get("ry", element.attrib.get("rx", 0))),
            )
        ]
    if tag == "polyline":
        return [points_path(element.attrib.get("points", ""), close=False)]
    if tag == "polygon":
        return [points_path(element.attrib.get("points", ""), close=True)]
    if tag in {"g", "svg"}:
        paths: list[str] = []
        for child in list(element):
            paths.extend(element_paths(child))
        return paths
    return []


def convert(svg_path: Path, dest_name: str) -> None:
    tree = ET.parse(svg_path)
    root = tree.getroot()
    paths = [p for p in element_paths(root) if p]
    if not paths:
        raise RuntimeError(f"No drawable paths in {svg_path.name}")
    stroke_width = root.attrib.get("stroke-width", "2")
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="24"',
        '    android:viewportHeight="24">',
    ]
    for path in paths:
        lines.extend(
            [
                "    <path",
                '        android:fillColor="#00000000"',
                '        android:strokeColor="#FF1C1916"',
                f'        android:strokeWidth="{stroke_width}"',
                '        android:strokeLineCap="round"',
                '        android:strokeLineJoin="round"',
                f'        android:pathData="{path}" />',
            ]
        )
    lines.append("</vector>")
    lines.append("")
    (DEST / f"{dest_name}.xml").write_text("\n".join(lines), encoding="utf-8")


def main() -> None:
    DEST.mkdir(parents=True, exist_ok=True)
    missing = []
    for source_name, dest_name in MAPPING.items():
        svg = SRC / f"{source_name}.svg"
        if not svg.exists():
            missing.append(source_name)
            continue
        convert(svg, dest_name)
        print(f"converted {source_name} -> {dest_name}")
    if missing:
        raise SystemExit(f"Missing SVGs: {missing}")


if __name__ == "__main__":
    main()
