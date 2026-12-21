# Chess Mentor

Android chess-training app for Chess.com account **ilgluss** with optional Lichess import.

## Current implementation
- Kotlin + Jetpack Compose Android app.
- Room database for imported games and PGN.
- Chess.com PubAPI archive import for `ilgluss`.
- Lichess public PGN export; enter your Lichess username in the app.
- WorkManager periodic sync (12-hour interval) and manual sync.
- Duplicate-safe storage using stable game IDs.

## Build
GitHub Actions builds a debug APK on every push to `main`. Download it from the Actions run's Artifacts section.
You can also open the project in Android Studio and run the `app` configuration.

## Current limitations
This is the import/storage milestone. Stockfish analysis, tactical motif classification, adaptive sparring and spaced-repetition training are the next milestones and are not yet represented as completed features.
The public Chess.com API cache may update no more frequently than every 12 hours. Android may delay periodic background work. Only publicly accessible games are imported.

## Architecture
Public APIs → sync worker → normalized PGN → Room → Stockfish analysis → weakness model → spaced repetition → adaptive sparring.
