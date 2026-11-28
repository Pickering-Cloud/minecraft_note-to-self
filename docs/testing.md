# Manual testing

Code that touches Minecraft cannot be unit tested easily, so each milestone has a manual checklist here. Run it before marking the milestone done, and note the date, the Remind Me! version and the environment in the results table.

Automated tests for `core` run with `./gradlew test`. Reports are written to `core/build/reports/tests/test/index.html`.

## How to find the log

- Dev client: `neoforge/run/logs/latest.log` (and the console running Gradle).
- A real instance: `<instance folder>/logs/latest.log`. In the CurseForge app, Prism Launcher and the Modrinth App, open the instance folder from the instance's menu.

## M0: Skeleton

### Dev client

1. From the project root, run `./gradlew runClient`.
2. Wait for the title screen.
3. Expected: the log contains this line, with no errors from `remindme` before or after it:
   `Remind Me! 0.1.0 loaded (client-side only)`
4. Open Mods on the title screen. Expected: "Remind Me!" is listed with version 0.1.0, licence "All Rights Reserved", and the description from `neoforge.mods.toml`.
5. Create a singleplayer world, join it, then quit. Expected: no errors or warnings mentioning `remindme`.

### Real modpack instance

1. Run `./gradlew build`, then copy `neoforge/build/libs/remindme-0.1.0.jar` into the `mods` folder of a NeoForge 1.21.1 modpack instance.
2. Launch the instance.
3. Expected: the same log line as above appears in `logs/latest.log`, and the game reaches the title screen with no new errors.
4. Join a singleplayer world. Expected: no errors mentioning `remindme`.

### Multiplayer (client-side only check)

1. With the mod installed on the client only, join a NeoForge 1.21.1 server that does **not** have the mod (a local dedicated server or one you play on).
2. Expected: you connect normally, with no "missing mod" or channel mismatch screen.
3. Optional: put the jar in a dedicated server's `mods` folder and start the server. Expected: the server starts normally. The client entry point is not loaded on a server, so there is no "loaded" log line there.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | Dev client | Pass | Reported by author |
| 2026-11-28 | 0.1.0 | Real instance, Remind Me! only (1 mod) | Pass | Reported by author. No other mods installed, so not yet tried alongside a real modpack |
| 2026-11-28 | 0.1.0 | Multiplayer server without the mod | Pass | Reported by author |

## M1: Data model and storage

M1 is pure `core` code with no in-game behaviour yet, so it is covered by unit tests rather than a manual checklist.

1. From the project root, run `./gradlew build`.
2. Expected: the build succeeds and the report at `core/build/reports/tests/test/index.html` shows 66 tests, all passing, in these classes: `WorldDataTest`, `WorldKeyTest`, `WorldDataCodecTest`, `MigrationTest`, `WorldStoreTest`, `OnceReporterTest`, `RemindMeCoreTest`.

Deferred to M2 (first in-game use of storage): confirm that Gson can read and write the model records inside the real game. The unit tests run on a plain JVM; NeoForge loads mods as Java modules, and that is where a reflection problem would show. The M2 checklist will include it.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (66 tests) | Run by Claude Code |
