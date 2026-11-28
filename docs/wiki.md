# Note to Self wiki

A complete guide to Note to Self for Minecraft 1.21.1 (NeoForge). For a shorter overview, see the [README](../README.md).

## Contents

- [What it does](#what-it-does)
- [Installing](#installing)
- [The notebook](#the-notebook)
- [Quick notes](#quick-notes)
- [Reminders](#reminders)
- [Conditions in detail](#conditions-in-detail)
- [When reminders fire](#when-reminders-fire)
- [The /remind command](#the-remind-command)
- [The welcome-back screen](#the-welcome-back-screen)
- [Settings](#settings)
- [Keys and commands](#keys-and-commands)
- [Your files](#your-files)
- [Multiplayer](#multiplayer)
- [Modpacks and modded items](#modpacks-and-modded-items)
- [Limits](#limits)
- [Troubleshooting](#troubleshooting)
- [Getting help](#getting-help)

## What it does

Note to Self helps you pick up where you left off. It gives every world its own notebook, lets you set reminders that trigger on things that happen in game, and shows you the important parts when you next join.

- **Notebook:** a current goal and as many notes as you like, for each singleplayer world and each server.
- **Reminders:** a message that pops up when its conditions become true, such as "I have 3 diamonds" or "I am in the Nether".
- **Welcome-back screen:** your goal, pinned notes and any reminders that fired as you joined.

It is client-side only. It never needs to be on the server, and it makes no network connections of any kind.

## Installing

1. Install NeoForge for Minecraft 1.21.1, or use any NeoForge 1.21.1 modpack. Any NeoForge 21.1 build works.
2. Download Note to Self from CurseForge or Modrinth, or add it from your launcher's mod browser.
3. Put the jar in your instance's `mods` folder and start the game.

You can check it loaded in the Mods screen, where it appears as "Note to Self" with its notepad icon.

To update, replace the old jar with the new one. Your notes are kept in a separate folder (see [Your files](#your-files)) and are not touched by updating.

## The notebook

Press **N** in game to open the notebook.

![The notebook with a current goal and a pinned note](images/Note2.png)

### Current goal

The box at the top holds one line describing what you are working towards, for example "Get the reactor online". It saves as you type and is shown first on the welcome-back screen. Clear the box to remove the goal.

### Notes

Below the goal is the list of notes. Click a note to select it, then use the buttons:

| Button | What it does |
| --- | --- |
| New | Write a new note |
| Edit | Open the selected note in the editor (double-clicking a note does the same) |
| Delete | Delete the selected note, after asking you to confirm |
| Pin / Unpin | Pinned notes are marked **[Pinned]** and appear on the welcome-back screen |
| Move up / Move down | Change the order of notes |
| Reminders | Open the [reminder list](#reminders) |

### The note editor

Notes are plain text and can span several lines. The editor fills the screen and shows how many characters you have used out of 4000 below the box.

![The note editor with a long note and the character counter](images/Note1.png)

Press **Save** to keep your changes, or **Cancel** (or Escape) to leave without saving. A note must contain some text to be saved.

## Quick notes

Two ways to write a note without opening the notebook:

- Press **Shift + N**, type a line and press **Enter**. Escape cancels.
- Type `/note <text>` in chat, for example `/note Left the spare pickaxe in the blue chest`.

Both add a new note to the end of the current world's notebook.

## Reminders

A reminder has three parts:

1. A **message**, which is what you will see when it fires.
2. One or more **conditions**. All of them must be true at the same time.
3. A **firing policy**: once, or every time with a cooldown.

Open the reminder list from the notebook's **Reminders** button.

### The reminder list

Each reminder shows its message, a summary of its conditions and a status:

| Status | Meaning |
| --- | --- |
| [Waiting 50%] | A one-shot reminder that has not fired yet. The percentage is how many of its conditions are true right now. |
| [Repeats 50%] | A repeating reminder, with the same percentage. |
| [Fired] | A one-shot reminder that has already fired. Press **Re-arm** to use it again. |
| [Off] | Turned off. It never fires until you turn it back on. |

The percentage updates about once a second while the screen is open. "On joining" conditions are left out of it, because they are only true at the moment you join.

| Button | What it does |
| --- | --- |
| New | Create a reminder |
| Edit | Edit the selected reminder |
| Delete | Delete it, after asking you to confirm |
| Turn off / Turn on | Pause or resume the reminder |
| Re-arm | Forget that the reminder has fired, so it can fire again the next time its conditions become true |

### Creating a reminder

1. Press **New**.
2. Type a message, for example "Build a diamond pickaxe".
3. Press **Add condition**, choose a type and fill it in (see below), then press **Save** on the condition screen.
4. Add more conditions if you like. They are joined with "and".
5. Press **Fires: Once** to switch between **Once** and **Every time**. For Every time, type a cooldown in minutes in the box beside it.
6. Press **Save**.

![The reminder editor with two conditions, neither met yet](images/Reminder1.png)

The editor marks each condition **[Met]** or **[Not yet]**, and shows item counts such as `(0/3)`. The total at the top right shows how many conditions are met.

![The same reminder with one of two conditions met](images/Reminder3.png)

When a reminder fires, a toast appears in the top right corner:

![A reminder toast in game](images/Reminder4.jpeg)

Changing a reminder's conditions or firing policy re-arms it, so an edited reminder can fire again.

### Adding a condition

On the condition screen, press **Type** to cycle through the condition types. Each type asks for different details. A line at the bottom shows the condition as it will read in the list, in green when it is valid.

![Adding a "Has items" condition for 2 sticks](images/Reminder2.png)

For items, tags, dimensions and biomes, press **Choose...** to open a searchable list instead of typing the ID. Search by the name you see in game or by the ID. The list includes everything from every installed mod.

## Conditions in detail

| Type | True when | You fill in |
| --- | --- | --- |
| Has items | You carry at least the given number of an item, or of all items in a tag added together | An item ID (or a tag starting with `#`) and a count |
| In a dimension | You are in that dimension | A dimension ID |
| In a biome | You are standing in that biome | A biome ID |
| Experience level | Your experience level is at least the number | A level |
| Near a place | You are within the radius of a point, in the same dimension | X, Y, Z and a radius in blocks |
| On joining | You have just joined the world | Nothing |

### Has items

- Counts your main inventory, hotbar, armour slots and off hand. Items inside shulker boxes, bundles and other containers are not counted.
- An ID without a namespace means Minecraft's: `diamond` is the same as `minecraft:diamond`. Modded items need their namespace, for example `create:brass_ingot`.
- Tags start with `#` and count every matching item together. For example, `#c:ingots/iron` with a count of 16 is true when you carry 16 iron ingots in total, whichever mod they come from. `#minecraft:logs` counts every kind of log.

### Dimension and biome

Common IDs:

| Dimension | ID |
| --- | --- |
| Overworld | `minecraft:overworld` |
| The Nether | `minecraft:the_nether` |
| The End | `minecraft:the_end` |

Biome IDs look like `minecraft:plains` or `minecraft:deep_dark`. Modded dimensions and biomes work the same way; use **Choose...** to find their IDs.

### Near a place

- **Use my position** fills in X, Y and Z from where you are standing, and the dimension you are in.
- The area is a sphere centred on the middle of the block, so height counts too. A radius of 10 around your base is true anywhere within 10 blocks of that point, including above and below it.
- It is only true in the dimension where the point was saved.

### On joining

True only during the check made when you join the world. Use it on its own for a "next time I play" reminder, or with other conditions, for example "on joining and in the Nether".

## When reminders fire

Reminders fire when their conditions **become** true, not for as long as they stay true. If you set "3 diamonds" and already carry 5, it fires once when it first sees that; it does not keep firing while you hold them.

- **Once:** fires the first time, then shows [Fired] and stops. Press Re-arm to use it again.
- **Every time:** fires each time the conditions go from false to true. After firing, it waits for the cooldown. If the conditions become true again during the cooldown, that time is skipped; it fires on the next change after the cooldown ends. A cooldown of 0 means no wait.

Reminders are checked:

- when you join a world,
- straight away when your inventory changes,
- and about once a second otherwise (see the check interval in [Settings](#settings)).

Reminders that fire as you join are shown as cards on the welcome-back screen instead of toasts. If the welcome screen does not open, they appear as toasts.

Reminders remember whether their conditions were true when you left. If you log out holding 3 diamonds, the "3 diamonds" reminder does not fire again when you log back in.

## The /remind command

`/remind` creates a one-shot reminder with a single condition, straight from chat. Tab completion suggests IDs.

| Command | Example |
| --- | --- |
| `/remind item <item> <count> <message>` | `/remind item minecraft:diamond 3 Craft a pickaxe` |
| `/remind tag <tag> <count> <message>` | `/remind tag c:ingots/iron 16 Make a bucket and shears` (no `#`) |
| `/remind dimension <dimension> <message>` | `/remind dimension minecraft:the_nether Bring fire resistance` |
| `/remind biome <biome> <message>` | `/remind biome minecraft:swamp Collect slime balls` |
| `/remind level <level> <message>` | `/remind level 30 Enchant the sword` |
| `/remind here <radius> <message>` | `/remind here 8 Empty the furnaces` (uses where you are standing now) |
| `/remind login <message>` | `/remind login Check the wheat farm` |

Unknown IDs are refused with a message, so a typo cannot create a reminder that never fires. To add more conditions or make it repeat, edit the reminder from the Reminders screen afterwards.

## The welcome-back screen

When you join a world, Note to Self shows a screen with, in order:

1. The tutorial card (first join of each new world only).
2. Reminders that fired as you joined, in purple.
3. Your current goal.
4. Your pinned notes.
5. Your other notes, hidden until you press **Show notes**.

Close it with **Close** or Escape. Press **Notebook** (or the notebook key, N) to go straight to the notebook. In singleplayer the game is paused while it is open.

It opens once per join, and only when no other screen is open, so it never interrupts anything. By default it only appears when there is something to show; see [Settings](#settings) to change that.

The tutorial card has a **Don't show again** button, which turns the tutorial off for every world.

## Settings

Open them in game from Mods, Note to Self, Config, or edit `config/notetoself-client.toml` in your game folder.

| Setting | Default | What it does |
| --- | --- | --- |
| Welcome screen (`loginScreen`) | `IF_CONTENT` | `ALWAYS`: every time you join. `IF_CONTENT`: only if there is a goal, a pinned note, a fired reminder or the tutorial. `NEVER`: never. |
| Show tutorial (`showTutorial`) | On | The tutorial card on the first join of each new world. |
| Reminder toast duration (`toastDurationSeconds`) | 5 | Seconds a reminder toast stays on screen, from 1 to 30. |
| Reminder check interval (`checkIntervalTicks`) | 20 | How often reminders are checked, in ticks (20 ticks is 1 second), from 5 to 200. Inventory changes are always checked straight away. |

## Keys and commands

| Key or command | What it does |
| --- | --- |
| N | Open the notebook (also from the welcome-back screen) |
| Shift + N | Quick note |
| `/note <text>` | Add a note |
| `/remind ...` | Add a one-shot reminder (see [above](#the-remind-command)) |

Change the keys in Options, Controls, Key Binds, under "Note to Self". The commands are client-side, so they work on any server, even one without the mod.

## Your files

Everything is stored on your computer, in your game folder (the instance folder in most launchers, the one containing `mods` and `saves`):

```
notetoself/worlds/
  sp-New%20World.json          singleplayer world whose save folder is "New World"
  sp-New%20World.json.bak      the previous version, kept on every save
  mp-play.example.net.json     the server play.example.net
config/notetoself-client.toml  settings
```

- **Back up** by copying the `notetoself` folder.
- **Saving** happens automatically shortly after each change, when you leave a world and when you close the game. Each save is written to a temporary file first and then swapped in, so a crash or power cut cannot leave a half-written file.
- **Damaged files** are moved aside with `.corrupt-<date and time>` added to the name, and the `.bak` is loaded instead. Nothing is ever deleted.
- **Editing by hand** is possible: the files are plain JSON, described in [data-format.md](data-format.md). Leave the world first, or your changes may be overwritten.

### Renamed, copied or deleted worlds

- Renaming a world from the game's Edit World screen keeps its notes.
- Renaming or copying the save folder by hand starts a new, empty notebook. Rename the matching `sp-<folder name>.json` file to bring your notes across.
- Deleting a world leaves its notes file behind. Delete the file yourself if you no longer need it.

## Multiplayer

- Each server has its own notebook, stored on your computer, not on the server. Other players cannot see your notes.
- The server does not need the mod, and you can use it on servers you do not control.
- A server is identified by the address you type to connect. Connecting by a different address (for example the IP instead of the name) gives a separate notebook. Rename `mp-<old address>.json` to `mp-<new address>.json` to move your notes.
- If a server uses several worlds behind one address (for example a lobby and survival), they share one notebook.

## Modpacks and modded items

Note to Self has no code for any particular mod. Items, tags, dimensions and biomes are stored by their IDs, so anything from any mod works in reminders and in the pickers.

If you remove a mod, reminders that use its content are kept and shown as "unknown item (...)". They never fire while the mod is missing, and work again if you add it back.

Modpack makers may include the unmodified mod in public or private packs without asking. See the [LICENSE](../LICENSE).

## Limits

| Thing | Limit |
| --- | --- |
| Note | 4000 characters |
| Current goal | 200 characters, one line |
| Quick note | 256 characters |
| Reminder message | 256 characters, one line |
| Conditions per reminder | 8 |
| Picker results shown | 500 at a time; type more to narrow the search |

There is no limit on the number of notes or reminders.

## Troubleshooting

**The welcome-back screen does not appear.**
With the default setting it only appears when there is something to show. Set a goal or pin a note, or change Welcome screen to `ALWAYS` in the settings. It also does not open if another screen is already open when you join.

**A reminder did not fire.**
- Check it is not [Off] or [Fired] in the reminder list.
- Open it and look for any condition marked [Not yet].
- Remember that reminders fire when conditions become true. If they were already true when you created or last left it, change something (for example drop an item and pick it up) or press Re-arm.
- For Every time reminders, it may still be in its cooldown.

**A modded item shows as "unknown item".**
The mod that adds it is not installed, or the ID is misspelt. Use **Choose...** to pick it from the list.

**The notebook says it cannot be changed.**
- "Saved by a newer version of Note to Self": the file was written by a later version. Update the mod. The file is left untouched until you do.
- "Could not be read": the file is damaged. Look in `logs/latest.log` for details and in `notetoself/worlds/` for the `.corrupt` and `.bak` files.

**"Note to Self is not working right now."**
Something went wrong inside the mod. It stops that one feature instead of crashing the game. Please report it with your `logs/latest.log`.

**My keybinds reset.**
If you used a development build called "Remind Me!", its settings do not carry over. Set the keys again in Controls.

## Getting help

Report bugs and suggest features on [GitHub](https://github.com/Pickering-Cloud/minecraft_note-to-self/issues). For bugs, please include your Minecraft, NeoForge and Note to Self versions, your modpack (or mod list), what you did and what happened, and your `logs/latest.log`.
