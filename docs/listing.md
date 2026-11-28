# Store listing text

Text and settings for the CurseForge and Modrinth pages. Copy from here so both pages stay the same. Update it with each release.

## Settings for both sites

| Setting | Value |
| --- | --- |
| Name | Remind Me! |
| Slug | `remind-me` (or the closest free one) |
| Summary | A per-world notebook and condition-based reminders, shown on a "welcome back" screen when you join. Client-side only. |
| Minecraft version | 1.21.1 |
| Loader | NeoForge |
| Environment | Client only. Modrinth: client side Required, server side Unsupported. CurseForge: tick Client (not Server) when uploading the file. |
| Licence | All Rights Reserved (Modrinth: "Custom", linking to the LICENSE file, or "All Rights Reserved" if offered) |
| Category | Utility / quality of life (pick the closest on each site; the exact names differ) |
| Release type for 0.9.0 | Beta |
| Source and issues links | Only if the GitHub repository is public (see the note at the end) |
| Icon | Square PNG, at least 256 x 256. Not made yet. |
| Screenshots | Welcome-back screen, notebook, reminder editor with progress marks, item picker, a reminder toast. |

## Description

Paste everything between the lines below as the page description (both sites accept Markdown).

---

**Remind Me!** helps you remember what you were doing between sessions. Keep a notebook for each world, set reminders that trigger on in-game conditions, and see it all on a "welcome back" screen when you next join.

Made for anyone who plays big modpacks in bursts and loads a world after two weeks away with no idea what they were in the middle of.

### Notebook

- One notebook per singleplayer world and per multiplayer server.
- Write, edit, pin and reorder notes, and set a "current goal".
- Press **N** to open it, **Shift + N** for a quick note, or type `/note <text>`.

### Reminders

- "When I have 3 diamonds, remind me to craft a diamond pickaxe."
- "When I enter the Nether, remind me to bring fire resistance."
- "When I'm near my base, remind me to empty the furnaces."

Conditions: **has items** (an item or a tag, such as `#c:ingots/iron`), **in a dimension**, **in a biome**, **experience level**, **near a place** and **on joining**. Combine several, and choose whether the reminder fires once or every time with a cooldown.

- A toast pops up when a reminder fires.
- The reminder list shows how close each one is, and the editor marks each condition as met or not yet.
- Searchable pickers for items, tags, dimensions and biomes, including every installed mod's.
- Quick reminders from chat: `/remind item minecraft:diamond 3 Craft a pickaxe` (also `tag`, `dimension`, `biome`, `level`, `here` and `login`).

### Welcome-back screen

When you join a world you see the reminders that fired as you joined, your goal and your pinned notes. Press Escape to close it, or N to go straight to the notebook. It can be set to always open, only when there is something to show (default), or never.

### Works in any modpack

Everything is stored by registry ID, so modded items, tags, dimensions and biomes just work, with no mod-specific code. Tested in All the Mods 10. If you remove a mod, reminders that use its items are kept and shown as "unknown item".

### Client-side only

Install it on your own game. It works on any server, including ones you do not control, and servers do not need it.

### Safe and private

- Built never to crash your game: if something goes wrong inside the mod, it logs the problem once and stops doing that one thing.
- Saves are atomic, with a backup of the previous copy, and damaged files are set aside rather than deleted.
- No network connections of any kind: no telemetry, no update checks. Your notes are plain JSON files in `remindme/worlds/` in your game folder.

### Modpacks

You are welcome to include Remind Me! in your modpack without asking, as long as the jar is unchanged and comes from this page.

### Beta

This is a beta. Every planned feature is in; version 1.0.0 follows after more long-running testing. Please report problems with your Remind Me! and NeoForge versions, your modpack and your `logs/latest.log`.

---

## Changelog for 0.9.0

Paste as the file's changelog on both sites.

---

First public beta.

- Per-world notebook with a current goal, pinned notes, quick capture (Shift + N) and `/note`.
- Reminders with item, tag, dimension, biome, experience level, proximity and on-joining conditions; fire once or repeatedly with a cooldown.
- Reminder list and editor with searchable pickers and live progress, plus `/remind` for quick reminders.
- Welcome-back screen with fired reminders, goal and pinned notes, and a first-join tutorial.
- Settings in Mods, Remind Me!, Config.
- Client-side only; works with any NeoForge 21.1 build on Minecraft 1.21.1.

---

## Before publishing: GitHub links

The README, the mod's metadata (`issueTrackerURL`, `displayURL`) and the bug report form point to the GitHub repository. If the repository is private, players cannot open those links or report issues there. Either make the repository public before publishing, or point the issue link somewhere players can reach (for example the CurseForge or Modrinth comments, or a Discord) and leave the source link off the listings.
