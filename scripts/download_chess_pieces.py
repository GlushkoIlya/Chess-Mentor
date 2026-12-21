#!/usr/bin/env python3
"""Download the 12 Cburnett chess-piece SVGs used by Chess Mentor.

Run from any directory: python3 scripts/download_chess_pieces.py
"""
from __future__ import annotations
import argparse
import sys
import urllib.error
import urllib.request
from pathlib import Path

UPSTREAM_REVISION = "b2b4edf3113300787556442c6645b73d3980cdec"
UPSTREAM_BASE = ("https://raw.githubusercontent.com/lichess-org/lila/" + UPSTREAM_REVISION + "/public/piece/cburnett")
PIECES = ("wK", "wQ", "wR", "wB", "wN", "wP", "bK", "bQ", "bR", "bB", "bN", "bP")

def download_piece(name: str, destination: Path) -> None:
    request = urllib.request.Request(f"{UPSTREAM_BASE}/{name}.svg", headers={"User-Agent": "Chess-Mentor-piece-downloader/1.0"})
    with urllib.request.urlopen(request, timeout=30) as response:
        data = response.read()
    if b"<svg" not in data.lstrip()[:500].lower():
        raise ValueError(f"Upstream response for {name}.svg is not an SVG")
    destination.parent.mkdir(parents=True, exist_ok=True)
    temporary = destination.with_suffix(destination.suffix + ".tmp")
    temporary.write_bytes(data)
    temporary.replace(destination)
    print(f"OK  {destination}")

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir", type=Path, help="destination folder (default: <repo>/web/pieces)")
    args = parser.parse_args()
    root = Path(__file__).resolve().parent.parent
    output = args.output_dir.resolve() if args.output_dir else root / "web" / "pieces"
    try:
        for piece in PIECES:
            download_piece(piece, output / f"{piece}.svg")
    except (urllib.error.URLError, TimeoutError, OSError, ValueError) as error:
        print(f"Download failed: {error}", file=sys.stderr)
        return 1
    print(f"Downloaded {len(PIECES)} sprites into {output}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
