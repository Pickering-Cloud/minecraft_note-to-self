# CLAUDE.md: Note to Self

Read this file at the start of every session. Read `BRIEF.md`, `MILESTONES.md` and `ROADMAP.md` when you need detail.

## What this project is

Note to Self is a **client-side-only Minecraft mod**: a per-world notebook plus condition-based reminders, shown to the player on a "welcome back" screen when they join a world. It must work in any modpack with no mod-specific code. Automatic activity tracking is **v2** and is out of scope until v1.0 ships.

## Status

Update this section at the end of each milestone.

- Current milestone: M6 (code work done on branch `m6-hardening`, together with the M7 release prep for a 0.9.0 beta; the one-week soak test, a second large modpack, a dedicated server check and the multiplayer checklists are still to do before 1.0.0). Release plan agreed 2026-11-28: 0.9.0 Beta on CurseForge and Modrinth now, 1.0.0 after the soak test.
- M4: done (tag `m4-done` on `cc8c3c8`). PR #8 merged, CI green, manual tests passed on 2026-11-28 except multiplayer (not run).
- M5: done (tag `m5-done` on `178d966`). PRs #9 and #10 merged, CI green, manual tests passed on 2026-11-28 in the dev client and All the Mods 10 (NeoForge 21.1.266), except multiplayer (not run).
- Last completed milestone: M5
- Known issues:
  - The build fails if the project folder name contains `!` (see `docs/decisions.md`). The local folder must be `Remind-Me`, not `Remind-Me!`.
  - The project lives in OneDrive. OneDrive can turn `build/` folders into read-only cloud placeholders, and Gradle then fails with "Unable to delete directory". Fix: delete `core/build` and `neoforge/build` and build again. Better: mark the `build` folders "Always keep on this device", or move the project out of OneDrive.
  - M0 was tested in a real instance with only Note to Self installed, not yet alongside a real modpack (M6 covers large packs).
- Manual tests outstanding: M6 checklist in `docs/testing.md` (soak test, second large modpack, server safety, failure handling) and the multiplayer sections of the M4 and M5 checklists.
- Pull requests: `gh` is not installed. Push the branch and give the author a compare link; the author opens and merges the PR.

## Locked decisions

- Client-side only. No server component, no networking, no telemetry, no network calls of any kind.
- Everything is referenced by registry ID strings and tags. No hard dependency on any other mod.
- Storage is versioned, human-readable JSON with a `schemaVersion` field. Use Gson (shipped with Minecraft). Do not add other JSON libraries.
- Reminder conditions combine with AND only in v1.
- Pure logic lives in `core`, which contains **no Minecraft or loader imports**. Loader modules are thin adapters.
- Failure policy: any error inside the mod degrades to "mod does nothing" and logs once. It must never crash the game or corrupt saved data.

## Decided in M0 (details and reasons in `docs/decisions.md`)

- Minecraft version: 1.21.1
- Loader: NeoForge 21.1.267 (ModDevGradle 2.0.148, Gradle 9.2.1, from the official 1.21.1 MDK). Built against 21.1.267 but accepts any 21.1 build (`neo_version_range=[21.1.1,)`); after using a new NeoForge API, check `./gradlew :neoforge:compileJava -Pneo_version=21.1.1` still compiles.
- Mappings: Mojang official, plus Parchment 2024.11.17 (build time only)
- Java version: 21 (Gradle toolchain downloads it; Gradle itself runs on JDK 17+)
- Mod ID and base package: `notetoself`, `io.github.bpickering2108.remindme` (core code in `...remindme.core`; the Java package keeps the old name, see `docs/decisions.md`)
- Licence: All Rights Reserved
- Version: semantic versioning, `0.x.y` until the M7 release of `1.0.0`. Set in `gradle.properties` (`mod_version`). 0.9.0 is the public beta.
- Client-side only: `@Mod(dist = Dist.CLIENT)` and client-side dependencies. `displayTest` does not exist in NeoForge 21.1, so do not add it.

## Decided in M2 (details in `docs/decisions.md`)

- Keybinds: N opens the notebook, Shift+N opens quick capture (both `KeyConflictContext.IN_GAME`).
- Notebook screen plus a separate full-size editor screen. Note operations live in `core.notebook.Notebook`; the open world's data lives in `core.notebook.NotebookSession`, which the adapter opens on login and closes on logout and shutdown.
- Text limits: note 4000, goal 200 (one line), quick capture 256.

## Decided in M3 (details in `docs/decisions.md`)

- Welcome screen: opens once per join when no other screen is open; cards from `core.login.LoginCards`, drawn generically via `CardView` and `CardListWidget`. Escape or Close dismisses; the notebook key opens the notebook. Pauses singleplayer.
- Tutorial card on the first join of each new world (no file yet; the file is written on that join). "Don't show again" sets `showTutorial = false`.
- Client config `config/notetoself-client.toml`: `loginScreen`, `showTutorial`. Add reminder options when first used.

## Decided in M4 (details in `docs/decisions.md`)

- Engine in `core.reminder`: `Conditions` (pure evaluators), `ReminderEngine` (edge detection, firing policy, unseen flags), `PlayerSnapshot`. Repeating reminders skip transitions inside the cooldown. Proximity is a sphere around the block centre.
- Adapter in `client.reminder`: `SnapshotBuilder`, `ReminderChecker` (login check from `LoginScreenTrigger`, then on inventory change via `Inventory.getTimesChanged()` and every `checkIntervalTicks`), `ReminderToasts` (vanilla `SystemToast`, one per reminder).
- Config adds `toastDurationSeconds` and `checkIntervalTicks`.

## Decided in M5 (details in `docs/decisions.md`)

- Reminder operations in `core.reminder.Reminders` (save, delete, setEnabled, rearm; changing conditions or policy re-arms). Message 256 characters, one line; 8 conditions at most.
- Screens: `ReminderListScreen` (from the notebook's Reminders button), `ReminderEditScreen`, `ConditionEditScreen`, `PickerScreen` (500 rows at most). Registry reads in `client.GameIds`.
- IDs are compared and saved in full form (`core.reminder.Ids.full`: no namespace means `minecraft:`).
- Progress: `Conditions.progress` (met of total, "on joining" excluded) shown as a percentage in the list and as per-condition marks in the editor; recalculated once a second via `ReminderChecker.snapshotNow`.
- `/remind` subcommands: `item`, `tag`, `dimension`, `biome`, `level`, `here`, `login`; unknown IDs are refused.
- Fired-at-login reminders are `FIRED_REMINDER` welcome cards, marked seen when the welcome screen closes; toasts if it does not open.

## Architecture

```
(repository root)
  core/            pure Java: model, storage, migrations, condition evaluators, scoring (v2)
  neoforge/        adapter: events, screens, keybinds, commands, snapshot builder; builds the mod jar
  docs/            decisions.md, testing.md
  BRIEF.md  MILESTONES.md  ROADMAP.md  CLAUDE.md
```

`core` has no Minecraft or NeoForge on its classpath, so forbidden imports fail to compile. The `neoforge` jar task copies `core`'s classes into the single mod jar.

Data flow for reminders: the loader adapter builds a `PlayerSnapshot` (plain data) on inventory change and on a throttled interval, passes it to `core` evaluators, and receives a list of reminders that fired. The adapter handles display only.

The login screen is built from generic **cards** (goal, pinned note, fired reminder). v2 adds an auto-summary card, so do not hard-code the card list into the screen.

## Data model (settled in M1; full format in `docs/data-format.md`)

- `WorldData { schemaVersion, goal, notes[], reminders[], firedState{reminderId -> ReminderState} }`, immutable records in `core.model`.
- `Note { id, text, pinned, order, createdAt, updatedAt }`
- `Reminder { id, message, conditions[], policy { mode: oneShot | repeating, cooldownSeconds }, enabled }`
- `ReminderState { lastFiredAt, lastMet, unseen }`
- `Condition` sealed variants: `Inventory(item, minCount)` (tag if `item` starts with `#`), `Dimension(id)`, `Biome(id)`, `XpLevel(level)`, `Proximity(dimension, x, y, z, radius)`, `OnLogin`, plus `Unknown(type, rawJson)` for anything unreadable (kept, never matches).
- `Config { loginScreen, toastDurationSeconds, checkIntervalTicks }`, filled by the adapter from NeoForge's `ModConfigSpec`.
- Storage: `core.storage.WorldStore` (load, debounced `requestSave`, `flush`, `close`), files at `<game dir>/notetoself/worlds/<key>.json`. Keys from `WorldKey.singleplayer(saveFolder)` and `WorldKey.multiplayer(address)`. Rules in `docs/decisions.md`.

Unknown or missing IDs (for example a removed mod) are data, not errors. Display them as "unknown item" and keep them.

## Commands

Confirmed in M0. Run from the repository root.

```
./gradlew build          # compile, test, produce neoforge/build/libs/notetoself-<version>.jar
./gradlew test           # unit tests (core)
./gradlew runClient      # dev client (game folder: neoforge/run/)
```

## Conventions

- Language: Java at the version chosen in M0. Keep it simple and readable. Prefer plain classes and records over clever abstractions.
- Prefer small files and small methods. One responsibility per class.
- All user-facing text goes through translation keys. Provide `en_us` and `en_gb` language files. Write English text, comments and docs in British English, and do not use em dashes or emojis anywhere.
- Logging: use the loader's logger. Log errors once per cause, not per tick.
- Event handlers: wrap in try/catch at the boundary, log, and carry on.
- Performance: no allocation or heavy work every tick. Use events or a throttled timer.
- Do not add dependencies without asking. If one is truly needed, explain why and what it costs.

## Testing

- `core` has unit tests for every behaviour: serialisation round trip, migrations, corrupt file recovery, each condition type, edge detection, cooldowns.
- Minecraft-facing code cannot be unit tested easily. Keep it thin, and add a manual test checklist to `docs/testing.md` for each milestone.
- You cannot play the game. When a change needs in-game verification, say exactly what the author should do and what they should see.

## Working agreements

1. **Do not guess Minecraft or loader APIs.** Names, signatures and mappings change between versions. Check the official template, the loader docs, or the decompiled and mapped sources in the Gradle cache. If you are unsure, say so and ask rather than inventing a method.
2. **One milestone at a time.** Follow `MILESTONES.md` in order. Do not start v2 work, and do not add features that are not in the brief. Put new ideas in `ROADMAP.md`.
3. **Small commits.** Commit when a task's acceptance criteria pass. Tag milestones (`m1-done`, and so on).
4. **Ask before big choices.** Anything affecting the data format, public behaviour, dependencies or project structure needs the author's agreement. Record the outcome in `docs/decisions.md` with a date.
5. **Be honest about status.** If tests fail, a feature is partial, or something is untested in game, say so plainly. Do not mark a milestone done early.
6. **Keep the data safe.** Any change to the storage format needs a schema version bump, a migration and a test.
7. **At the end of each session**, update the Status section above and note any manual tests the author still needs to run.

## Out of scope for v1 (do not build)

Automatic tracking or summaries, waypoints or maps, cloud sync, sharing between players, server-side features, OR or nested conditions, multi-loader or multi-version support, any network access.
