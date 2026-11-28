# Remind Me!

A client-side Minecraft mod that helps you remember what you were doing between sessions. Keep a personal notebook for each world, set reminders that trigger on in-game conditions, and see it all on a "welcome back" screen when you next join.

> **Status: early development (pre-alpha).** The project skeleton is in place, but none of the features below exist yet. See [Roadmap and progress](#roadmap-and-progress).

[![Build](https://github.com/BPickering2108/minecraft_remind-me/actions/workflows/build.yml/badge.svg)](https://github.com/BPickering2108/minecraft_remind-me/actions/workflows/build.yml)

---

## Contents

- [Why](#why)
- [Planned features (v1)](#planned-features-v1)
- [Requirements](#requirements)
- [Installation](#installation)
- [Frequently asked questions](#frequently-asked-questions)
- [Privacy](#privacy)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Roadmap and progress](#roadmap-and-progress)
- [Reporting bugs](#reporting-bugs)
- [Security](#security)
- [Licence](#licence)

## Why

If you play big modpacks in bursts, you know the feeling: you load a world after two weeks away and have no idea what you were in the middle of. Vanilla has no notes, so people fall back on paper, a notes app or signs scattered around the base.

Remind Me! keeps that information in the game, attached to the world it belongs to, and shows it to you at the moment you need it.

## Planned features (v1)

### Notebook

- Per-world notes: one notebook per singleplayer save or multiplayer server.
- Create, edit, delete, pin and reorder notes. Plain text, multi-line.
- A "current goal" line, shown first when you join.
- Quick capture: press a key to jot a note without leaving the game, or type `/note <text>`.

### Reminders

A reminder has a message, one or more conditions, and a firing policy. Examples:

- "When I have 3 diamonds, remind me to craft a diamond pickaxe."
- "When I enter the Nether, remind me to bring fire resistance."
- "When I'm near my base, remind me to empty the furnaces."

Condition types:

| Condition | Triggers when |
| --- | --- |
| Inventory | You hold at least N of an item, or of any item in a tag (for example `#c:ingots/iron`) |
| Dimension | You enter a dimension |
| Biome | You enter a biome |
| XP level | You reach a given level |
| Proximity | You are within a radius of saved coordinates in a given dimension |
| On login | You join the world |

Create reminders from the notebook's Reminders screen, or quickly with `/remind`, for example `/remind item minecraft:diamond 3 Craft a pickaxe`. All conditions on a reminder must be true at once (AND). A reminder can fire once or repeat with a cooldown. When one fires, you get a toast, and anything that fired while you weren't looking appears on the welcome-back screen.

### Welcome-back screen

- Opens when you join a world: your goal, pinned notes and any fired reminders.
- Configurable: always, only when there is something to show (default), or never.
- Closes with a single key press and never traps you or blocks play.

### Works with any modpack

Items, tags, dimensions and biomes are referenced by their registry IDs, so modded content works without any mod-specific code. If you remove a mod, reminders that mention its items are kept and shown as "unknown item" rather than causing errors.

### Safe by design

- Never crashes the game. If something goes wrong inside the mod, it logs the problem once and stops doing that one thing.
- Never corrupts your data. Saves are atomic (written to a temporary file, then swapped in), with a backup of the previous good copy.
- Negligible performance cost. Checks run on inventory changes and a throttled timer, never heavy work every tick.

## Requirements

| | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| Mod loader | NeoForge 21.1 (21.1.267 or newer) |
| Java | 21 (bundled with the official launcher and most third-party launchers) |

No other mods are required.

## Installation

No release is published yet. Once one is:

1. Install NeoForge for Minecraft 1.21.1, or use a NeoForge 1.21.1 modpack.
2. Download the Remind Me! jar from the releases page (Modrinth and CurseForge listings are planned for v1.0).
3. Put the jar in your instance's `mods` folder.
4. Launch the game.

To try a development build now, download the `remindme-jar` artefact from the latest successful [Build workflow run](https://github.com/BPickering2108/minecraft_remind-me/actions/workflows/build.yml), or build it yourself (see below).

## Frequently asked questions

**Does it need to be installed on the server?**
No. Remind Me! is client-side only. Install it on your own game and it works on any server, including ones you don't control. Servers do not need it, and it does nothing if installed on one.

**Will it work in my modpack?**
It is designed to work in any NeoForge 1.21.1 pack, with no mod-specific code. Please [report](#reporting-bugs) any pack where it misbehaves.

**Where are my notes stored?**
Locally, as human-readable JSON files you can open in a text editor. The exact location will be documented here when storage is built (milestone M1).

**What happens if I rename my world or the server changes address?**
This will be defined and documented in milestone M1.

**Does it track what I do automatically?**
Not in v1. Version 1 only stores what you write. Automatic "last time you were..." summaries are a possible v2 feature. If they arrive, they will be local only, visible, deletable and switchable off.

**Does it support Fabric or other Minecraft versions?**
Not at launch. The code is structured so other loaders and versions can be added later if there is demand.

## Privacy

Remind Me! makes **no network connections of any kind**: no telemetry, no analytics, no update checks, no cloud sync. Everything it stores stays in files on your computer.

## Building from source

### Prerequisites

- Git.
- A JDK, version 17 or newer, to run Gradle. You don't need JDK 21 installed: Gradle downloads it automatically for compiling.
- Roughly 3 GB of free disk space for Gradle caches and the decompiled game.

> **Windows note:** do not put the project in a folder whose name contains `!` (for example `Remind-Me!`). Java treats `!` followed by a path separator as a jar separator, and the build fails in the NeoForm recompile step.

### Commands

Run these from the repository root. On Windows, use `gradlew.bat` (or `.\gradlew` in PowerShell) instead of `./gradlew`.

```sh
git clone https://github.com/BPickering2108/minecraft_remind-me.git
cd minecraft_remind-me

./gradlew build       # compile, run the unit tests and build the mod jar
./gradlew test        # run the core unit tests only
./gradlew runClient   # launch a development Minecraft client with the mod loaded
```

The first build downloads and decompiles Minecraft, so it takes several minutes. Later builds are much faster.

The mod jar is written to `neoforge/build/libs/remindme-<version>.jar`. The dev client's game folder, including logs and worlds, is `neoforge/run/`.

### IDE setup

- **IntelliJ IDEA:** open the repository folder and import it as a Gradle project. Run configurations are generated by ModDevGradle.
- **VS Code:** install the Extension Pack for Java, open the folder and let the Gradle import finish.

## Project structure

```
core/       Pure Java logic: data model, storage, migrations, condition evaluators.
            Contains no Minecraft or NeoForge code, so it is fully unit tested.
neoforge/   The NeoForge adapter: events, screens, keybinds, commands, and building a
            plain-data snapshot of the player for core to evaluate. Produces the mod jar.
docs/       decisions.md (why things are the way they are) and testing.md (manual test checklists).
BRIEF.md        Product brief and v1 scope.
MILESTONES.md   The v1.0 plan, milestone by milestone.
ROADMAP.md      Ideas and plans beyond v1.0.
CLAUDE.md       Working instructions for AI-assisted development.
```

The mod jar contains the classes from both `core` and `neoforge`.

## Roadmap and progress

| Milestone | Outcome | Status |
| --- | --- | --- |
| M0 | Decisions recorded, empty mod that loads, CI | In review |
| M1 | Data model and crash-safe storage | Not started |
| M2 | Notebook UI and quick capture | Not started |
| M3 | Welcome-back screen | Not started |
| M4 | Reminder engine | Not started |
| M5 | Reminder UI and delivery | Not started |
| M6 | Hardening in large modpacks | Not started |
| M7 | Release 1.0 | Not started |

Details are in [MILESTONES.md](MILESTONES.md). Ideas beyond v1 are in [ROADMAP.md](ROADMAP.md).

## Reporting bugs

Open an issue on [GitHub](https://github.com/BPickering2108/minecraft_remind-me/issues) and include:

- Minecraft, NeoForge and Remind Me! versions.
- The modpack name and version, or your mod list.
- What you did, what you expected and what happened.
- Your `logs/latest.log` (and any crash report), attached as a file or linked via a paste site.

## Security

See [SECURITY.md](SECURITY.md) for how to report a vulnerability privately.

## Licence

Copyright (c) 2026 BPickering2108. All rights reserved. See [LICENSE](LICENSE).

Remind Me! is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
