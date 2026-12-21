/* Same-origin entry point: browsers block constructing Worker directly from a CDN URL. */
const STOCKFISH_BASE = 'https://cdn.jsdelivr.net/npm/stockfish@16.0.0/src/';
self.Module = {
  locateFile(path) {
    return new URL(path, STOCKFISH_BASE).href;
  }
};
importScripts(STOCKFISH_BASE + 'stockfish-nnue-16-single.js');
