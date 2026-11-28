# Note to Self: Project Brief

Name: **Note to Self** (renamed from the working title "Remind Me!" before the first release, 2026-11-28).

## One-line summary

A client-side Minecraft mod that gives the player a personal notebook and a condition-based reminder system, shown to them when they next join a world. It is designed to work in any modpack.

## The problem

Players of large modpacks leave a world for days or weeks and come back with no idea what they were in the middle of. Vanilla has no notes, and most packs have no consistent way to remember intent. People resort to paper, external note apps, or signs scattered around the base.

## Vision (long term)

1. **v1 (this brief):** the player writes the notes and sets the reminders. The mod stores them per world and surfaces them at the right moment.
2. **v2 (later, see ROADMAP.md):** the mod also observes play in a generic, mod-agnostic way and offers an automatic "last time you were..." summary.

v1 is deliberately player-driven. The automation is the hard and uncertain part, so it comes after v1 has been used and the real needs are known.

## Goals for v1

- Capture a note in two seconds without leaving the game flow (keybind and `/note`).
- Show a clear "welcome back" screen on joining a world: pinned notes, current goal, any reminders that fired while away or on login.
- Reminders that trigger on game conditions, for example "when I have 3 diamonds, remind me to craft a diamond pickaxe".
- Works in any modpack, with modded items, dimensions and biomes, without any mod-specific code.
- Safe: never corrupts a save, never crashes the game, negligible performance cost.

## Non-goals for v1

- No automatic activity tracking or summarising (that is v2).
- No server-side component. Players must not need the server owner to install anything.
- No cloud sync, accounts, telemetry or network access of any kind.
- No waypoint or map features. Map mods already do this well. Revisit only if users ask.
- No multi-loader or multi-version support at launch (architecture must allow it, but ship one target first).

## Target users

- Modpack players who keep long-running worlds and play in bursts.
- Multiplayer players on servers they do not control.
- The author first, so build what is actually useful in real play.

## Functional scope (v1)

### Notes
- Create, edit, delete, pin and reorder notes. Plain text, multi-line.
- Optional "current goal": a single pinned line shown first on the login screen.
- Notes are per world (singleplayer save or multiplayer server). An optional "global" scope is a stretch goal.
- Quick capture: keybind opens a small text box; `/note <text>` adds a note instantly.

### Reminders
A reminder has a message, one or more conditions, and a firing policy.

Condition types in v1:
- **Inventory:** player has at least N of an item, or of an item tag.
- **Dimension:** player enters a dimension.
- **Biome:** player enters a biome.
- **XP level:** player reaches level N.
- **Proximity:** player is within R blocks of saved coordinates (in a given dimension).
- **On login:** shown every time (or the next time) the player joins.

Firing policy: one-shot (default) or repeating with a cooldown. Delivered as a toast, plus listed on the login screen if it fired while the screen was not visible.

Multiple conditions combine with AND in v1. OR and nesting are out of scope.

### Login screen
- Opens on joining a world if there is anything to show (configurable: always, only if something to show, never).
- Dismissible with one key press. Must never block play or trap the player.
- Built from "cards" (goal, pinned note, fired reminder). v2 will add an auto-summary card type, so keep card rendering generic.

### Config
- Login screen behaviour, toast duration, reminder check interval, keybinds.
- Localisation: ship `en_us` and `en_gb`. Other languages welcome later.

## Principles

1. **Do no harm.** Any failure in the mod must degrade to "mod does nothing", never a crash or data loss.
2. **Mod-agnostic by construction.** Refer to everything by registry ID strings and tags. No hard dependencies on other mods.
3. **Cheap.** Reminder checks run on inventory-change events or a throttled interval, never heavy work every tick.
4. **Boring storage.** Versioned, human-readable JSON. A user should be able to open and edit their notes in a text editor.
5. **Local only.** No network calls, ever.

## Success criteria for v1.0

- The author uses it in a real modpack world for at least two weeks and keeps using it.
- Runs without errors in at least two large modpacks and on a dedicated multiplayer server.
- Idle cost is not measurable in a profiler against the same pack without the mod.
- Data survives crashes, force-quits, world renames and mod updates (schema migration tested).
- Published on Modrinth (and CurseForge if desired) with a README, screenshots and changelog.

## Constraints and assumptions

- Developed with Claude Code, with the author playtesting every milestone.
- Single target (Minecraft version and loader) chosen in Milestone 0.
- Java version dictated by the chosen Minecraft version.
- Client-side only: declare it clearly in metadata so servers and launchers treat it correctly.

## Key risks

| Risk | Mitigation |
| --- | --- |
| Minecraft or loader API changes, or generated code uses outdated APIs | Pin versions, work from official templates, verify against decompiled sources and current docs, never guess method names |
| Crashes caused by other mods' items, tags or registries | Treat unknown IDs as data, not errors; wrap all event handlers defensively |
| Scope creep (waypoints, sync, sharing) | Non-goals above; anything new goes to ROADMAP.md first |
| UI work is slow and fiddly | Keep screens simple and vanilla-styled; no custom rendering framework |
| Per-world identity is ambiguous (renames, server address changes) | Decide the world key scheme in M1 and test rename and address cases |
