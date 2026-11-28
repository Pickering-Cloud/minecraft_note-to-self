# Changelog

All notable changes to Remind Me! are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Versions below 1.0.0 are pre-release development builds and may change without notice.

## [Unreleased]

### Added

- Project skeleton for Minecraft 1.21.1 and NeoForge 21.1, based on the official NeoForge ModDevGradle MDK.
- Gradle multi-project build: a pure Java `core` module (no Minecraft imports) and a `neoforge` adapter module that produces a single mod jar.
- Client-only entry point that logs one line on start-up: `Remind Me! <version> loaded (client-side only)`.
- Mod metadata, with the NeoForge and Minecraft dependencies declared client side.
- `en_us` and `en_gb` language files.
- Unit test setup for `core` using JUnit 5.
- GitHub Actions workflow that builds, tests and uploads the mod jar on every push and pull request.
- Project documentation: README, CHANGELOG, SECURITY, LICENSE, `docs/decisions.md` and `docs/testing.md`.
- Data model for notes, the current goal, reminders (inventory, dimension, biome, XP level, proximity and on-login conditions) and their firing state.
- Per-world storage as versioned, human-readable JSON in `<game dir>/remindme/worlds/`, with atomic, debounced saves, a `.bak` of the previous file, recovery from damaged files and a migration framework. Not yet connected to the game.
- `docs/data-format.md` describing the storage format.
- Notebook screen (default key N): current goal, list of notes, and buttons to create, edit, delete (with confirmation), pin and reorder notes. Notes are edited in a full-size multi-line editor.
- Quick note box (default key Shift+N): type a line and press Enter to save it.
- `/note <text>` client command that adds a note to the current world.
- Welcome-back screen on joining a world, built from cards: current goal, pinned notes, and the other notes (collapsed). Close it with Escape or Close, or press the notebook key to go straight to the notebook.
- Tutorial card on the first join of each new world, with a "Don't show again" button.
- Client config (`config/remindme-client.toml`, also in Mods, Remind Me!, Config): when the welcome screen appears (always, only if there is something to show, or never) and whether to show the tutorial.
- Reminders now fire in game. Conditions are checked when the inventory changes and once a second, and a reminder fires when its conditions become true: once for one-shot reminders, or at most once per cooldown for repeating ones. Each one shows a toast. There is no screen to create reminders yet; they can be added to the world file by hand (see `docs/data-format.md`).
- Config options for the reminder toast duration and the reminder check interval.
- Notes and the goal load when joining a world and save automatically after each change, on leaving the world and on closing the game. Singleplayer worlds and multiplayer servers each have their own notebook.

### Fixed

- CI failed on Linux because the Gradle wrapper script had Windows line endings.

[Unreleased]: https://github.com/BPickering2108/minecraft_remind-me/commits/main
