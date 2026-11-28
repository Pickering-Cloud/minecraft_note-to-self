# Data format

Note to Self stores each world's notes and reminders in one JSON file. You can open it in any text editor. Close the game (or at least leave the world) before editing it by hand, or your changes may be overwritten.

## Where the files are

```
<game dir>/notetoself/worlds/
  sp-New%20World.json                       singleplayer world whose save folder is "New World"
  sp-New%20World.json.bak                   the previous version, kept on every save
  mp-play.example.net.json                  multiplayer server play.example.net
  mp-play.example.net%3A25570.json          the same host on port 25570
  sp-Old.json.corrupt-20261128-120000       a damaged file that was moved aside (never deleted)
  sp-Old.json.v1                            the original of a file upgraded from schema version 1
```

The game directory is the instance folder in the CurseForge app, Prism Launcher or the Modrinth App (the one containing `mods` and `saves`).

File names are the world key plus `.json`. Characters other than letters, digits, `.`, `_` and `-` are percent-encoded (a space becomes `%20`). Multiplayer addresses are lower-cased, and a trailing dot and the default port `25565` are removed first.

To move a notebook to another world (for example after renaming a save folder or a server changing address), leave the world and rename the file.

## Schema version 1

```json
{
  "schemaVersion": 1,
  "goal": "Finish the castle",
  "notes": [
    {
      "id": "6f1c0e0a-6b0e-4c55-9a43-1d1b8f3c2a10",
      "text": "Build the reactor\nthen the farm",
      "pinned": true,
      "order": 0,
      "createdAt": "2026-11-28T10:15:30Z",
      "updatedAt": "2026-11-28T11:00:00Z"
    }
  ],
  "reminders": [
    {
      "id": "0b9d5a52-3f0f-4e1e-b1c4-2a8e5d7c9f01",
      "message": "Craft a diamond pickaxe",
      "conditions": [
        { "type": "inventory", "item": "minecraft:diamond", "minCount": 3 }
      ],
      "policy": { "mode": "oneShot", "cooldownSeconds": 0 },
      "enabled": true
    }
  ],
  "firedState": {
    "0b9d5a52-3f0f-4e1e-b1c4-2a8e5d7c9f01": {
      "lastFiredAt": "2026-11-28T11:00:00Z",
      "lastMet": true,
      "unseen": false
    }
  }
}
```

| Field | Meaning |
| --- | --- |
| `schemaVersion` | Format version. If missing, 1 is assumed. |
| `goal` | The "current goal" line. Empty for none. |
| `notes[].id` | Unique ID. If missing or duplicated, a new one is generated. |
| `notes[].text` | The note. Use `\n` for a new line. |
| `notes[].pinned` | Shown on the welcome-back screen. |
| `notes[].order` | Sort position, lowest first. |
| `notes[].createdAt`, `updatedAt` | ISO-8601 UTC timestamps. Epoch milliseconds are also accepted. |
| `reminders[].message` | Text shown when the reminder fires. |
| `reminders[].conditions` | All must hold for the reminder to fire (AND). See below. |
| `reminders[].policy.mode` | `oneShot` (default) or `repeating`. |
| `reminders[].policy.cooldownSeconds` | For `repeating`, the minimum time between firings. |
| `reminders[].enabled` | Disabled reminders are kept but never checked. |
| `firedState` | Managed by the mod, keyed by reminder ID. Safe to delete; reminders then behave as new. |

### Conditions

| `type` | Fields | Holds when |
| --- | --- | --- |
| `inventory` | `item`, `minCount` | The player has at least `minCount` of the item (a count below 1 means at least 1), counting the main inventory, hotbar, armour and offhand but not the contents of shulker boxes, bundles or backpacks. An `item` starting with `#` is an item tag, for example `#c:gems/diamond`. |
| `dimension` | `dimension` | The player is in the dimension, for example `minecraft:the_nether`. |
| `biome` | `biome` | The player is in the biome, for example `minecraft:plains`. |
| `xpLevel` | `level` | The player's level is at least `level`. |
| `proximity` | `dimension`, `x`, `y`, `z`, `radius` | The player is within `radius` blocks (straight-line distance) of the centre of that block, in that dimension. |
| `onLogin` | none | The player joins the world. With `oneShot` this means the next join; with `repeating`, every join. |

IDs from mods that are no longer installed are kept and simply never match. A condition with an unknown `type`, or with fields of the wrong kind, is kept exactly as written and never matches.

## Safety rules

- Saves are atomic: the new file is written to `.tmp` and renamed into place, and the previous file is kept as `.bak`.
- A file that cannot be read is moved aside as `.corrupt-<timestamp>` and the `.bak` is loaded instead. Nothing is deleted.
- A file written by a newer version of the mod is left untouched.
- Fields the mod does not recognise are ignored when reading, and are not written back.
