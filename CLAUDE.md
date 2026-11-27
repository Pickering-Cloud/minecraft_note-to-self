# CLAUDE.md: Remind Me!

Read this file at the start of every session. Read `BRIEF.md`, `MILESTONES.md` and `ROADMAP.md` when you need detail.

## What this project is

Remind Me! is a **client-side-only Minecraft mod**: a per-world notebook plus condition-based reminders, shown to the player on a "welcome back" screen when they join a world. It must work in any modpack with no mod-specific code. Automatic activity tracking is **v2** and is out of scope until v1.0 ships.

## Status

Update this section at the end of each milestone.

- Current milestone: M0 (not started)
- Last completed milestone: none
- Known issues: none

## Locked decisions

- Client-side only. No server component, no networking, no telemetry, no network calls of any kind.
- Everything is referenced by registry ID strings and tags. No hard dependency on any other mod.
- Storage is versioned, human-readable JSON with a `schemaVersion` field. Use Gson (shipped with Minecraft). Do not add other JSON libraries.
- Reminder conditions combine with AND only in v1.
- Pure logic lives in `core`, which contains **no Minecraft or loader imports**. Loader modules are thin adapters.
- Failure policy: any error inside the mod degrades to "mod does nothing" and logs once. It must never crash the game or corrupt saved data.

## To be decided in M0 (record the answers in `docs/decisions.md`, then update this file)

- Minecraft version: 1.21.1
- Loader (Fabric or NeoForge): NeoForge
- Mappings: TBD
- Java version: TBD (dictated by the Minecraft version)
- Mod ID and base package: TBD
- Licence: TBD

Do not assume the answers. Ask the author if they are not yet recorded.

## Architecture

```
logbook/
  core/            pure Java: model, storage, migrations, condition evaluators, scoring (v2)
  <loader>/        adapter: events, screens, keybinds, commands, snapshot builder
  docs/            decisions.md, testing.md
  BRIEF.md  MILESTONES.md  ROADMAP.md  CLAUDE.md
```

Data flow for reminders: the loader adapter builds a `PlayerSnapshot` (plain data) on inventory change and on a throttled interval, passes it to `core` evaluators, and receives a list of reminders that fired. The adapter handles display only.

The login screen is built from generic **cards** (goal, pinned note, fired reminder). v2 adds an auto-summary card, so do not hard-code the card list into the screen.

## Data model (sketch, refine in M1)

- `WorldData { schemaVersion, goal, notes[], reminders[], firedState }`
- `Note { id, text, pinned, order, createdAt, updatedAt }`
- `Reminder { id, message, conditions[], policy (oneShot | repeating + cooldown), enabled }`
- `Condition` sealed variants: `Inventory(itemOrTag, minCount)`, `Dimension(id)`, `Biome(id)`, `XpLevel(n)`, `Proximity(dimension, x, y, z, radius)`, `OnLogin`
- World key: singleplayer by save identity, multiplayer by normalised server address. Document rename behaviour in `docs/decisions.md`.

Unknown or missing IDs (for example a removed mod) are data, not errors. Display them as "unknown item" and keep them.

## Commands

Confirm these in M0 and correct them here.

```
./gradlew build          # compile, test, produce jar
./gradlew test           # unit tests (core)
./gradlew runClient      # dev client (task name may differ by loader template)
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
