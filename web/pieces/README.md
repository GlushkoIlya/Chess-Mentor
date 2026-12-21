# Chess piece sprites

The 12 SVG files in this directory (wK.svg through bP.svg) are the Cburnett chess-piece set by Colin M. L. Burnett.

- Original artwork: https://commons.wikimedia.org/wiki/Category:SVG_chess_pieces
- Upstream mirror: https://github.com/lichess-org/lila/tree/master/public/piece/cburnett
- Exact upstream revision used: b2b4edf3113300787556442c6645b73d3980cdec
- License: GPL-2.0-or-later. Consult the original source for any alternative licensing terms.

The SVGs are stored locally so the web board does not depend on a third-party image host at runtime. The downloader in scripts/download_chess_pieces.py re-fetches this exact pinned set into web/pieces/.

The chess-piece artwork is third-party material and remains under its original license; it is not relicensed by the Chess Mentor project.
