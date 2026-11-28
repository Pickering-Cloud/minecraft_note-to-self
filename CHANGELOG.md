# Changelog

All notable changes to Note to Self are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Versions below 1.0.0 are pre-release development builds and may change without notice.

## [Unreleased]

### Changed

- The GitHub repository is now `Pickering-Cloud/minecraft_note-to-self`; links in the mod and documents point there (the old address redirects).

## [0.9.0] - 2026-11-28

First public beta, under the name Note to Self (developed as "Remind Me!"). Mod ID `notetoself`; notes are stored in `notetoself/worlds/` and settings in `config/notetoself-client.toml`.

### Added

- Project skeleton for Minecraft 1.21.1 and NeoForge 21.1, based on the official NeoForge ModDevGradle MDK.
- Gradle multi-project build: a pure Java `core` module (no Minecraft imports) and a `neoforge` adapter module that produces a single mod jar.
- Client-only entry point that logs one line on start-up: `Note to Self <version> loaded (client-side only)`.
- Mod metadata, with the NeoForge and Minecraft dependencies declared client side.
- `en_us` and `en_gb` language files.
- Unit test setup for `core` using JUnit 5.
- GitHub Actions workflow that builds, tests and uploads the mod jar on every push and pull request.
- Project documentation: README, CHANGELOG, SECURITY, LICENSE, `docs/decisions.md` and `docs/testing.md`.
- Data model for notes, the current goal, reminders (inventory, dimension, biome, XP level, proximity and on-login conditions) and their firing state.
- Per-world storage as versioned, human-readable JSON in `<game dir>/notetoself/worlds/`, with atomic, debounced saves, a `.bak` of the previous file, recovery from damaged files and a migration framework. Not yet connected to the game.
- `docs/data-format.md` describing the storage format.
- Notebook screen (default key N): current goal, list of notes, and buttons to create, edit, delete (with confirmation), pin and reorder notes. Notes are edited in a full-size multi-line editor.
- Quick note box (default key Shift+N): type a line and press Enter to save it.
- `/note <text>` client command that adds a note to the current world.
- Welcome-back screen on joining a world, built from cards: current goal, pinned notes, and the other notes (collapsed). Close it with Escape or Close, or press the notebook key to go straight to the notebook.
- Tutorial card on the first join of each new world, with a "Don't show again" button.
- Client config (`config/notetoself-client.toml`, also in Mods, Note to Self, Config): when the welcome screen appears (always, only if there is something to show, or never) and whether to show the tutorial.
- Reminders now fire in game. Conditions are checked when the inventory changes and once a second, and a reminder fires when its conditions become true: once for one-shot reminders, or at most once per cooldown for repeating ones. Each one shows a toast.
- Config options for the reminder toast duration and the reminder check interval.
- Reminders screen, opened from the notebook: create, edit, delete, turn on or off and re-arm reminders. The editor has a message, any number of conditions (up to 8, all must be true) and a choice between firing once or every time with a cooldown in minutes.
- Searchable pickers for items and item tags (including modded ones), dimensions and biomes, and a "Use my position" button for proximity conditions.
- `/remind` client command for quick one-shot reminders: `/remind item <item> <count> <message>`, and likewise `tag`, `dimension`, `biome`, `level`, `here <radius>` and `login`, with tab completion.
- Reminders that fire as you join appear as cards on the welcome-back screen.
- Progress for reminders: the list shows the percentage of conditions currently met, and the editor marks each condition as met or not yet, with item counts.
- Notes and the goal load when joining a world and save automatically after each change, on leaving the world and on closing the game. Singleplayer worlds and multiplayer servers each have their own notebook.
- Mod icon, also shown in the Mods screen.

### Changed

- Hardening: every event handler, command, screen update and drawing method now catches errors, logs them once and carries on. If reminder checking fails, it pauses until you next join a world instead of retrying every second.
- The README is now a player guide: features, getting started, commands, settings and FAQ.
- Modpacks may include the unmodified mod without asking (see LICENSE).
- Bug report and feature request forms for GitHub issues.
- The project moved to the Pickering-Cloud organisation on GitHub; links in the mod and documents point there.
- The item picker opens instantly after the first time in each session: the list of items and tags is built once per world join (and again if you change language) instead of on every opening, which avoids a pause in large modpacks.
- The picker and reminder list work out the text they draw once, rather than on every frame.

### Fixed

- The note editor drew two character counters on top of each other. Only the game's own counter is shown now, with room below the text box.
- The mod required NeoForge 21.1.267 or newer, so it would not load in modpacks on older builds (for example All the Mods 10 on 21.1.266). It now accepts any NeoForge 21.1 build.
- An item, tag, dimension or biome ID typed without a namespace (for example `stick`) was accepted but never matched. Such IDs now mean `minecraft:` as in the rest of the game, and are saved in full.

- CI failed on Linux because the Gradle wrapper script had Windows line endings.

[Unreleased]: https://github.com/Pickering-Cloud/minecraft_note-to-self/compare/v0.9.0...HEAD
[0.9.0]: https://github.com/Pickering-Cloud/minecraft_note-to-self/releases/tag/v0.9.0
