#!/usr/bin/env python3
"""Download the pinned Stockfish 16 single-threaded browser engine files."""
from pathlib import Path
import sys
import urllib.error
import urllib.request
BASE = "https://cdn.jsdelivr.net/npm/stockfish@16.0.0/src/"
FILES = ("stockfish-nnue-16-single.js", "stockfish-nnue-16-single.wasm", "stockfish-nnue-16-single.nnue")
def main() -> int:
    target = Path(__file__).resolve().parent.parent / "web" / "engine"
    target.mkdir(parents=True, exist_ok=True)
    try:
        for name in FILES:
            request = urllib.request.Request(BASE + name, headers={"User-Agent": "Chess-Mentor-build/1.0"})
            with urllib.request.urlopen(request, timeout=90) as response:
                data = response.read()
            if not data:
                raise ValueError(f"Empty download: {name}")
            temporary = target / (name + ".tmp")
            temporary.write_bytes(data)
            temporary.replace(target / name)
            print(f"Downloaded {name} ({len(data)} bytes)")
    except (urllib.error.URLError, TimeoutError, OSError, ValueError) as exc:
        print(f"Stockfish download failed: {exc}", file=sys.stderr)
        return 1
    return 0
if __name__ == "__main__":
    raise SystemExit(main())
