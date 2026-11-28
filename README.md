# Note to Self

A client-side Minecraft mod that helps you remember what you were doing between sessions. Keep a notebook for each world, set reminders that trigger on in-game conditions, and see it all on a "welcome back" screen when you next join.

> **Status: beta (0.9.0).** Every v1 feature is in and tested in singleplayer and in All the Mods 10. Version 1.0.0 follows after a week of long-running testing. Please [report](#reporting-bugs) anything odd.

[![Build](https://github.com/Pickering-Cloud/minecraft_note-to-self/actions/workflows/build.yml/badge.svg)](https://github.com/Pickering-Cloud/minecraft_note-to-self/actions/workflows/build.yml)

---

## Contents

- [Why](#why)
- [Features](#features)
- [Requirements](#requirements)
- [Installation](#installation)
- [Getting started](#getting-started)
- [Commands and keys](#commands-and-keys)
- [Settings](#settings)
- [Frequently asked questions](#frequently-asked-questions)
- [Privacy](#privacy)
- [Reporting bugs](#reporting-bugs)
- [Modpacks](#modpacks)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Licence](#licence)

## Why

If you play big modpacks in bursts, you know the feeling: you load a world after two weeks away and have no idea what you were in the middle of. Vanilla has no notes, so people fall back on paper, a notes app or signs scattered around the base.

Note to Self keeps that information in the game, attached to the world it belongs to, and shows it to you when you need it.

## Features

### Notebook

- One notebook per singleplayer world and per multiplayer server.
- Create, edit, delete, pin and reorder notes. Plain text, multi-line.
- A "current goal" line, shown first when you join.
- Quick capture: press Shift + N to jot a line without leaving the game, or type `/note <text>`.

### Reminders

A reminder has a message, one or more conditions, and a firing policy. Examples:

- "When I have 3 diamonds, remind me to craft a diamond pickaxe."
- "When I enter the Nether, remind me to bring fire resistance."
- "When I'm near my base, remind me to empty the furnaces."

| Condition | True when |
| --- | --- |
| Has items | You carry at least N of an item, or of any items in a tag (for example `#c:ingots/iron`) |
| In a dimension | You are in that dimension |
| In a biome | You are in that biome |
| Experience level | Your level is at least N |
| Near a place | You are within a radius of saved coordinates, in the same dimension |
| On joining | You join the world |

- All conditions on a reminder must be true at once.
- A reminder fires when its conditions become true: **once**, or **every time** with a cooldown.
- When one fires you get a toast. Reminders that fire as you join appear on the welcome-back screen instead.
- The reminder list shows how close each reminder is (for example "[Waiting 50%]"), and the editor marks each condition as met or not yet.
- Searchable pickers for items, tags, dimensions and biomes, including every installed mod's.

### Welcome-back screen

- Opens when you join a world: fired reminders, your goal and pinned notes, with your other notes one click away.
- A short tutorial the first time you join each new world.
- Configurable: always, only when there is something to show (default), or never.
- Closes with Escape, and the N key takes you straight to the notebook. It never blocks play.

### Works with any modpack

Items, tags, dimensions and biomes are stored as their registry IDs, so modded content works with no mod-specific code. If you remove a mod, reminders that mention its items are kept and shown as "unknown item" rather than causing errors.

### Safe by design

- Built never to crash the game. If something goes wrong inside the mod, it logs the problem once and stops doing that one thing.
- Built never to lose your notes. Saves are atomic (written to a temporary file, then swapped in), with a backup of the previous good copy, and damaged files are set aside, never deleted.
- Cheap. Reminders are checked when your inventory changes and about once a second, never with heavy work every tick.

## Requirements

| | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| Mod loader | NeoForge 21.1 (any build) |
| Java | 21 (bundled with the official launcher and most third-party launchers) |

No other mods are required. Only your client needs it.

## Installation

1. Install NeoForge for Minecraft 1.21.1, or use a NeoForge 1.21.1 modpack.
2. Download Note to Self from CurseForge or Modrinth (or use your launcher's mod browser).
3. Put the jar in your instance's `mods` folder.
4. Launch the game.

## Getting started

1. Join a world. A "Welcome" screen explains the basics; press Escape to close it.
2. Press **N** to open the notebook. Type a goal at the top, and press **New** to write a note. **Pin** a note to see it on the welcome screen.
3. Press **Reminders** in the notebook, then **New**. Write a message, press **Add condition**, pick a type (for example Has items), press **Choose...** to find an item, and save.
4. Or type a reminder straight into chat: `/remind item minecraft:diamond 3 Craft a pickaxe`.

## Commands and keys

| Key or command | What it does |
| --- | --- |
| N | Open the notebook |
| Shift + N | Quick note |
| `/note <text>` | Add a note |
| `/remind item <item> <count> <message>` | Remind me when I carry at least this many of an item |
| `/remind tag <tag> <count> <message>` | The same for an item tag (without the `#`) |
| `/remind dimension <dimension> <message>` | Remind me when I am in a dimension |
| `/remind biome <biome> <message>` | Remind me when I am in a biome |
| `/remind level <level> <message>` | Remind me when I reach a level |
| `/remind here <radius> <message>` | Remind me when I come back within this many blocks of where I am standing |
| `/remind login <message>` | Remind me the next time I join |

Keys can be changed in Options, Controls, Key Binds, under "Note to Self". `/remind` reminders fire once; use the Reminders screen for repeating reminders or several conditions.

## Settings

In game: Mods, Note to Self, Config. File: `config/notetoself-client.toml`.

| Setting | Default | Meaning |
| --- | --- | --- |
| Welcome screen (`loginScreen`) | `IF_CONTENT` | `ALWAYS`, `IF_CONTENT` (only if there is a goal, pinned note, fired reminder or the tutorial) or `NEVER` |
| Show tutorial (`showTutorial`) | on | The tutorial card on the first join of each new world |
| Reminder toast duration (`toastDurationSeconds`) | 5 | Seconds a reminder toast stays on screen (1 to 30) |
| Reminder check interval (`checkIntervalTicks`) | 20 | How often reminders are checked, in ticks (5 to 200; 20 ticks is 1 second). Inventory changes are checked straight away |

## Frequently asked questions

**Does it need to be installed on the server?**
No. Note to Self is client-side only. Install it on your own game and it works on any server, including ones you don't control. Servers do not need it.

**Will it work in my modpack?**
It is designed to work in any NeoForge 1.21.1 pack, with no mod-specific code, and is tested in All the Mods 10. Please [report](#reporting-bugs) any pack where it misbehaves.

**Where are my notes stored?**
In `notetoself/worlds/` inside your game folder (the instance folder in most launchers), one JSON file per world or server. You can open them in a text editor; leave the world first, or your changes may be overwritten. The format is described in [docs/data-format.md](docs/data-format.md). Back up that folder to back up everything.

**What happens if I rename my world?**
Renaming a world from the game's Edit World screen keeps its notes. Renaming or copying the world's folder by hand starts a fresh notebook; rename the matching file in `notetoself/worlds/` (`sp-<folder name>.json`) to carry the notes over.

**What if I delete a world, or a server changes address?**
Deleting a world leaves its notes file behind, so nothing is lost by accident; delete the file yourself if you don't need it. A server is identified by the address you connect with, so a new address (or connecting by IP instead of name) starts a fresh notebook. Rename `mp-<old address>.json` to `mp-<new address>.json` to keep your notes.

**I removed a mod. What happens to reminders that use its items?**
They are kept, shown as "unknown item", and never fire. Add the mod back and they work again.

**Does it track what I do automatically?**
No. It only stores what you write.

**Does it support Fabric or other Minecraft versions?**
Not yet. The code is structured so other loaders and versions can be added later if there is demand.

## Privacy

Note to Self makes **no network connections of any kind**: no telemetry, no analytics, no update checks, no cloud sync. Everything it stores stays in files on your computer.

## Reporting bugs

Open an issue on [GitHub](https://github.com/Pickering-Cloud/minecraft_note-to-self/issues) using the bug report form. It asks for:

- Minecraft, NeoForge and Note to Self versions.
- The modpack name and version, or your mod list.
- What you did, what you expected and what happened.
- Your `logs/latest.log` (and any crash report).

## Modpacks

You are welcome to include Note to Self in a modpack, public or private, without asking, as long as the jar is unchanged and obtained from the official CurseForge or Modrinth page (pack formats that download it from there are fine). See [LICENSE](LICENSE).

## Building from source

### Prerequisites

- Git.
- A JDK, version 17 or newer, to run Gradle. You don't need JDK 21 installed: Gradle downloads it automatically for compiling.
- Roughly 3 GB of free disk space for Gradle caches and the decompiled game.

> **Windows note:** do not put the project in a folder whose name contains `!` (for example `Remind-Me!`). Java treats `!` followed by a path separator as a jar separator, and the build fails in the NeoForm recompile step.

### Commands

Run these from the repository root. On Windows, use `gradlew.bat` (or `.\gradlew` in PowerShell) instead of `./gradlew`.

```sh
git clone https://github.com/Pickering-Cloud/minecraft_note-to-self.git
cd minecraft_note-to-self

./gradlew build       # compile, run the unit tests and build the mod jar
./gradlew test        # run the core unit tests only
./gradlew runClient   # launch a development Minecraft client with the mod loaded
```

The first build downloads and decompiles Minecraft, so it takes several minutes. Later builds are much faster.

The mod jar is written to `neoforge/build/libs/notetoself-<version>.jar`. The dev client's game folder, including logs and worlds, is `neoforge/run/`.

## Project structure

```
core/       Pure Java logic: data model, storage, migrations, reminder engine.
            Contains no Minecraft or NeoForge code, so it is fully unit tested.
neoforge/   The NeoForge adapter: events, screens, keybinds, commands, and building a
            plain-data snapshot of the player for core to evaluate. Produces the mod jar.
docs/       decisions.md (why things are the way they are), testing.md (manual test
            checklists), data-format.md (the notes file format), listing.md (store page text).
BRIEF.md        Product brief and v1 scope.
MILESTONES.md   The v1.0 plan, milestone by milestone.
ROADMAP.md      Ideas and plans beyond v1.0.
CLAUDE.md       Working instructions for AI-assisted development.
```

Changes are listed in [CHANGELOG.md](CHANGELOG.md). Ideas beyond v1 are in [ROADMAP.md](ROADMAP.md).

## Licence

Copyright (c) 2026 BPickering2108. All rights reserved, with permission to include the unmodified mod in modpacks. See [LICENSE](LICENSE).

Note to Self is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.

## Buy Me A Coffee

[Buy me a coffee](https://pckr.ing/bmac)
