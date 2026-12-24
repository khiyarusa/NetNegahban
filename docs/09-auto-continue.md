# Auto-continue protocol
Execute stages 00-39 in order. After each: tests, commit, push, verify CI green, PROGRESS evidence, continue without waiting. Red CI: read log, fix first. Stuck >20min on one bug: park in PROGRESS, move on. Stop only for real blockers. Final: Release 1.0.0 verified (tag = green CI commit, APK/AAB assets, checksums).
