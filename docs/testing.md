# Manual testing

Code that touches Minecraft cannot be unit tested easily, so each milestone has a manual checklist here. Run it before marking the milestone done, and note the date, the Note to Self version and the environment in the results table.

Automated tests for `core` run with `./gradlew test`. Reports are written to `core/build/reports/tests/test/index.html`.

## How to find the log

- Dev client: `neoforge/run/logs/latest.log` (and the console running Gradle).
- A real instance: `<instance folder>/logs/latest.log`. In the CurseForge app, Prism Launcher and the Modrinth App, open the instance folder from the instance's menu.

## M0: Skeleton

### Dev client

1. From the project root, run `./gradlew runClient`.
2. Wait for the title screen.
3. Expected: the log contains this line, with no errors from `notetoself` before or after it:
   `Note to Self 0.1.0 loaded (client-side only)`
4. Open Mods on the title screen. Expected: "Note to Self" is listed with version 0.1.0, licence "All Rights Reserved", and the description from `neoforge.mods.toml`.
5. Create a singleplayer world, join it, then quit. Expected: no errors or warnings mentioning `notetoself`.

### Real modpack instance

1. Run `./gradlew build`, then copy `neoforge/build/libs/notetoself-0.1.0.jar` into the `mods` folder of a NeoForge 1.21.1 modpack instance.
2. Launch the instance.
3. Expected: the same log line as above appears in `logs/latest.log`, and the game reaches the title screen with no new errors.
4. Join a singleplayer world. Expected: no errors mentioning `notetoself`.

### Multiplayer (client-side only check)

1. With the mod installed on the client only, join a NeoForge 1.21.1 server that does **not** have the mod (a local dedicated server or one you play on).
2. Expected: you connect normally, with no "missing mod" or channel mismatch screen.
3. Optional: put the jar in a dedicated server's `mods` folder and start the server. Expected: the server starts normally. The client entry point is not loaded on a server, so there is no "loaded" log line there.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | Dev client | Pass | Reported by author |
| 2026-11-28 | 0.1.0 | Real instance, Note to Self only (1 mod) | Pass | Reported by author. No other mods installed, so not yet tried alongside a real modpack |
| 2026-11-28 | 0.1.0 | Multiplayer server without the mod | Pass | Reported by author |

## M1: Data model and storage

M1 is pure `core` code with no in-game behaviour yet, so it is covered by unit tests rather than a manual checklist.

1. From the project root, run `./gradlew build`.
2. Expected: the build succeeds and the report at `core/build/reports/tests/test/index.html` shows 66 tests, all passing, in these classes: `WorldDataTest`, `WorldKeyTest`, `WorldDataCodecTest`, `MigrationTest`, `WorldStoreTest`, `OnceReporterTest`, `RemindMeCoreTest`.

Deferred to M2 (first in-game use of storage): confirm that Gson can read and write the model records inside the real game. The unit tests run on a plain JVM; NeoForge loads mods as Java modules, and that is where a reflection problem would show. The M2 checklist will include it.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (66 tests) | Run by Claude Code |

## M2: Notebook UI and capture

Automated: `./gradlew build` runs 86 `core` tests, including `NotebookTest` (note operations) and `NotebookSessionTest` (opening, saving and read-only worlds).

The rest needs the game. Use the dev client (`./gradlew runClient`) unless a step says otherwise. After each section, check `latest.log` for `WARN` or `ERROR` lines mentioning Note to Self or `notetoself`. There should be none.

### Keybinds

1. Open Options, Controls, Key Binds. Expected: a "Note to Self" category with "Open notebook" on N and "Quick note" on Shift + N.
2. Join a singleplayer world. Expected: the log has a line like `Note to Self loaded notes for sp-New%20World (NEW)`.
3. Press N. Expected: the Notebook screen opens, the game pauses, the goal box is empty and the list says "No notes yet. Press New to write one."
4. Close it with Escape. Hold Shift and press N. Expected: only the "Quick note" box opens (not the notebook), the game does not pause, and the box does not already contain an "N".
5. Open chat (T) and press N while typing. Expected: an "n" appears in chat and the notebook does not open.

### Notes

1. In the notebook, press New. Type three lines of text and press Save. Expected: back in the notebook, the note shows its first line followed by "...".
2. Add two more notes. Select the third one and press Move up twice. Expected: it is now first. Move up is disabled for the top note and Move down for the bottom note.
3. Select a note and press Pin. Expected: it shows a gold "[Pinned]" label and the button now says Unpin. Press Unpin. Expected: the label goes.
4. Double-click a note. Expected: the editor opens with the full text. Change it and press Cancel. Expected: the note is unchanged. Edit it again, change it, press Save. Expected: the change is shown.
5. In the editor, delete all the text. Expected: Save is greyed out.
6. Select a note and press Delete. Expected: a confirmation screen that quotes the note. Press Cancel: the note stays. Press Delete again and confirm: it is removed.
7. Type a goal in "Current goal". Close and reopen the notebook. Expected: the goal is still there.

### Quick capture and `/note`

1. Press Shift + N, type `quick test` and press Enter. Expected: the box closes and "Note saved" appears above the hotbar. The note is at the bottom of the notebook list.
2. Press Shift + N, type something, press Escape. Expected: nothing is saved.
3. In chat, type `/note command test` and press Enter. Expected: chat shows "Note saved" and the note is in the notebook.
4. Type `/note` with no text. Expected: a normal "incomplete command" error, and no crash.

### Saving and reloading

1. Leave the world (Save and Quit to Title). Open `neoforge/run/notetoself/worlds/` and open the `sp-...json` file in a text editor. Expected: readable JSON containing `"schemaVersion": 1`, the goal and every note, with the order and pin state you set. This confirms Gson works inside the game (deferred from M1).
2. Close the game completely, start it again and rejoin the world. Expected: the goal and all notes are back, in the same order and pin state.
3. Create a second world and open the notebook. Expected: it is empty (notes are per world).
4. Add a note, then close the game window directly (the X button, not Save and Quit) within a second or two. Restart and rejoin. Expected: the note is there.

### Multiplayer

Use any NeoForge 1.21.1 or vanilla 1.21.1 server that does not have Note to Self installed. A LAN world opened from a second instance also works, but LAN uses a new port each time, so its notes do not carry over between sessions (known limit).

1. Join the server, add a note with N and another with `/note`. Leave, rejoin. Expected: both notes are there. The file is `mp-<address>.json`.
2. Restart the game and rejoin. Expected: the notes are still there.

### Robustness

1. With the notebook open and several notes, resize the window several times, including very small, and maximise it. Expected: no crash; the layout adjusts, and the goal text is kept.
2. Change GUI Scale to the largest value and open the notebook. Expected: everything is usable (buttons may be narrow) and nothing crashes.
3. In the editor, paste a very long text (for example 5000 characters). Expected: it stops at 4000 characters (the counter shows `4000 / 4000`), Save works, and the list shows the first line cut with "...".
4. Resize the window while the editor is open with unsaved text. Expected: the text is kept.
5. Write a note that is one very long line with no spaces. Expected: the list entry is cut with "..." and does not overflow the screen.
6. Optional, read-only safety: leave the world, change `"schemaVersion": 1` to `999` in its file, rejoin and open the notebook. Expected: a red message that the notes were saved by a newer version, all buttons disabled, `/note` refused. Leave the world and check the file is unchanged, then set it back to `1`.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (86 tests) | Run by Claude Code |
| 2026-11-28 | 0.1.0 | Dev client, singleplayer | Pass | Reported by author. Includes the Gson in-game check deferred from M1 |
| 2026-11-28 | 0.1.0 | Multiplayer server without the mod | Pass | Reported by author |

## M3: Login screen

Automated: `./gradlew build` runs 94 `core` tests, including `LoginCardsTest` (which cards appear, their order and when the screen opens) and the new-world tests in `NotebookSessionTest`.

Use the dev client. Settings are in Mods, Note to Self, Config (file: `neoforge/run/config/notetoself-client.toml`). Start with the defaults: Welcome screen `IF_CONTENT`, Show tutorial on. After each section, check `latest.log` for `WARN` or `ERROR` lines mentioning Note to Self or `notetoself`.

### First join and tutorial

1. Create a new singleplayer world. Expected: once the terrain has loaded, a "Welcome" screen opens with one green card, "Getting started with Note to Self". Its text names your actual keys (N and Shift + N by default). The game is paused.
2. Press Escape. Expected: the screen closes and you can play normally.
3. Leave and rejoin the same world without adding anything. Expected: no welcome screen (nothing to show, and the tutorial only shows once per world).
4. Check `neoforge/run/notetoself/worlds/`. Expected: the world has a file even though it has no notes. This is how the mod remembers it has seen the world.

### Rejoin with content

1. In that world, open the notebook (N). Set a goal, add three notes, pin two of them and put one of the pinned ones first. Leave and rejoin.
2. Expected: a "Welcome back" screen with, in order: a gold "Current goal" card, two aqua "Pinned note" cards in your order, then a grey "Other notes (1)" card that says the notes are hidden.
3. Press Show notes. Expected: the grey card lists the unpinned note and the button changes to Hide notes. Press it again to collapse.
4. Press N. Expected: the welcome screen closes and the notebook opens.
5. Rejoin, then press Close. Expected: the screen closes.
6. Rejoin, then press Shift + N and some other keys (for example E, T, Space). Expected: none of them close the screen or open anything.
7. Unpin both notes and clear the goal, leaving only unpinned notes. Rejoin. Expected: no welcome screen (unpinned notes alone are not a reason to open it).

### Long content and window size

1. Pin a note with a very long text (several paragraphs, plus one very long word with no spaces). Rejoin. Expected: the card wraps the text, line breaks are kept, nothing runs off the card, and the list scrolls with the mouse wheel and the arrow keys. A scrollbar appears on the right.
2. With the welcome screen open, resize the window, including very small, and change GUI Scale to the largest. Expected: no crash; cards rewrap to the new width.

### Settings

1. Set Welcome screen to `NEVER`. Rejoin the world with a goal. Expected: no welcome screen.
2. Set it to `ALWAYS`. Join a world with no notes or goal (not a brand new one). Expected: a "Welcome back" screen that says "Nothing to remind you about yet."
3. Set it back to `IF_CONTENT`. Create another new world. On the tutorial card, press Don't show again. Expected: the tutorial disappears (the screen closes if nothing else is on it), and Show tutorial is now off in Config. Create a third new world. Expected: no tutorial.
4. Turn Show tutorial back on in Config.

### Multiplayer

1. Join a server without the mod for the first time (or one whose `mp-...json` you have deleted). Expected: the tutorial appears, as it is a new world for Note to Self.
2. Add a goal, leave and rejoin. Expected: the welcome screen shows the goal. The game does not pause on a server (normal for multiplayer).

### Other screens on join

1. Join a world where you died on your last visit, or where another mod opens its own screen on join. Expected: the welcome screen waits until that screen is closed, then opens.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (94 tests) | Run by Claude Code |
| 2026-11-28 | 0.1.0 | Dev client, singleplayer | Pass | Reported by author |
| 2026-11-28 | 0.1.0 | Multiplayer server without the mod | Pass | Reported by author |

## M4: Reminder engine

Automated: `./gradlew build` runs 128 `core` tests. `ConditionsTest` covers every condition type; `ReminderEngineTest` covers edge detection, one-shot and repeating firing, cooldowns (including a clock going backwards), on-login reminders, unseen flags and fired state surviving a save and reload.

M4 has no screen for creating reminders yet (that is M5), so these tests add reminders by editing the world file. Use the dev client. Leave the world (back to the title screen) before every edit, or your change is overwritten. World files are in `neoforge/run/notetoself/worlds/`; the format is in `docs/data-format.md`. After each section, check `latest.log` for `WARN` or `ERROR` lines mentioning Note to Self or `notetoself`.

### Diamond pickaxe example

1. Create a creative singleplayer world called `Reminders`, join it once, then leave. Open `neoforge/run/notetoself/worlds/sp-Reminders.json` and replace `"reminders": []` with:

   ```json
   "reminders": [
     {
       "id": "pickaxe",
       "message": "Craft a diamond pickaxe",
       "conditions": [ { "type": "inventory", "item": "minecraft:diamond", "minCount": 3 } ],
       "policy": { "mode": "oneShot", "cooldownSeconds": 0 },
       "enabled": true
     }
   ]
   ```

2. Join the world. Expected: no toast (you have no diamonds).
3. Take 2 diamonds from the creative inventory. Expected: no toast.
4. Take a third diamond (3 or more in total, in any slots). Expected: within a second, a toast in the top right titled "Note to Self" saying "Craft a diamond pickaxe". It stays for about 5 seconds.
5. Drop the diamonds and pick them up again. Expected: no second toast (one-shot).
6. Leave the world and open the file. Expected: `firedState` has a `pickaxe` entry with a `lastFiredAt` time, `"lastMet": true` and `"unseen": false`.

### Repeating, cooldown and rejoining

1. Leave the world and add a second reminder to the list:

   ```json
   {
     "id": "nether",
     "message": "Bring flint and steel",
     "conditions": [ { "type": "dimension", "dimension": "minecraft:the_nether" } ],
     "policy": { "mode": "repeating", "cooldownSeconds": 60 },
     "enabled": true
   }
   ```

2. Join, then go to the Nether (for example `/execute in minecraft:the_nether run tp @s ~ 100 ~`). Expected: one toast, "Bring flint and steel". Staying in the Nether shows no more toasts.
3. Within a minute, return to the Overworld and go back to the Nether. Expected: no toast (still in the cooldown).
4. Wait until a minute has passed since the toast, return to the Overworld and go back to the Nether. Expected: a toast.
5. While in the Nether, leave the world and rejoin. Expected: no toast on joining (you were already in the Nether when you left).

### Other condition types

Leave the world before each step and replace the reminder list with one reminder of that type (use the shape above with a new `id`; `"mode": "repeating"` with `"cooldownSeconds": 0` lets you repeat a test).

1. Item tag: `{ "type": "inventory", "item": "#minecraft:logs", "minCount": 5 }`. Expected: a toast once you carry 5 logs in total, of any mix of wood types.
2. Biome: `{ "type": "biome", "biome": "minecraft:desert" }`. Expected: a toast on walking or teleporting into a desert.
3. XP level: `{ "type": "xpLevel", "level": 5 }`. Expected: a toast after `/xp add @s 5 levels`.
4. Proximity: stand somewhere, press F3 and note the block position (`Block:` line), then use `{ "type": "proximity", "dimension": "minecraft:overworld", "x": X, "y": Y, "z": Z, "radius": 8 }`. Join, fly more than 8 blocks away (including straight up), then come back. Expected: a toast when you come back within 8 blocks, not when you are directly above but further than 8 blocks.
5. On login, one-shot: `{ "type": "onLogin" }` with `"mode": "oneShot"`. Expected: a toast just after joining (shown over the welcome screen, if it opens), and no toast on the next join.
6. On login, repeating: the same with `"mode": "repeating"` and `"cooldownSeconds": 0`. Expected: a toast on every join.
7. Removed mod: `{ "type": "inventory", "item": "removedmod:widget", "minCount": 1 }` together with an unknown type `{ "type": "future" }` in a second reminder. Expected: no toast, no errors in the log, and both reminders still in the file after leaving.

### Settings

1. In Mods, Note to Self, Config, set Reminder toast duration to 15. Fire a reminder. Expected: the toast stays for about 15 seconds.
2. Set Reminder check interval to 200 (10 seconds). With the XP reminder, run `/xp add @s 5 levels`. Expected: the toast can take up to 10 seconds. With the diamond reminder (re-armed by deleting its `firedState` entry), picking up the third diamond still shows the toast at once, because inventory changes are checked straight away.
3. Set both back to the defaults (5 and 20).

### Multiplayer

1. Join a server without the mod, leave, add the diamond reminder to its `mp-...json` file, and rejoin. Collect 3 diamonds. Expected: the toast, as in singleplayer.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (128 tests) | Run by Claude Code |
| 2026-11-28 | 0.1.0 | Dev client, singleplayer | Pass | Reported by author. Also run in All the Mods 10 (NeoForge 21.1.266) |
| | 0.1.0 | Multiplayer server without the mod | Not run | The author does not play on servers. Still to test |

## M5: Reminder UI and delivery

Automated: `./gradlew build` runs 150 `core` tests, including `IdsTest` (short IDs), progress in `ConditionsTest`, `RemindersTest` (saving, validation, deleting, turning on and off, re-arming) and the fired-reminder card in `LoginCardsTest`.

Use the dev client, ideally with at least one content mod installed as well (for modded items, tags, dimensions and biomes). Settings are at their defaults. After each section, check `latest.log` for `WARN` or `ERROR` lines mentioning Note to Self or `notetoself`.

### Reminder list and editor

1. Join a world and press N. Expected: the notebook has a Reminders button next to Done. Press it. Expected: a "Reminders" screen saying there are no reminders yet.
2. Press New. Expected: a "New reminder" screen with a Message box, an empty condition list ("Add at least one condition"), Add condition, Edit condition and Remove buttons, a "Fires: Once" button, and Save (greyed out) and Cancel.
3. Type a message. Expected: Save is still greyed out (no condition yet).
4. Press Add condition. Expected: a condition screen with a Type button showing "Has items", an item ID box with Choose..., and an "At least" box.
5. Press Choose.... Expected: a searchable list of every item, with icons, names and IDs, followed by item tags. Type `diamond`. Expected: the list narrows to matching items and tags, and the count below updates. Select Diamond (double click, or select and press Select). Expected: back on the condition screen with `minecraft:diamond` filled in, and a green preview line such as "3 x Diamond" once the count is 3.
6. Press Done, then Save. Expected: back on the Reminders list, with the reminder shown as "[Waiting] 3 x Diamond" under its message.
7. Select the reminder and press Edit. Change the message only and save. Then edit again and press Cancel after changing something. Expected: the first change is kept and the second is discarded.
8. Press Escape on any reminder screen. Expected: it goes back one screen without saving.

### Every condition type in the editor

Create one reminder per type (or several conditions on one reminder) and check that each saves and is described correctly in the list:

1. Has items with a tag: use Choose... and pick a tag such as `#minecraft:logs` (tags are listed after the items). Expected: "5 x #minecraft:logs".
2. In a dimension: Choose... lists the world's dimensions (including modded ones). Expected: "in minecraft:the_nether".
3. In a biome: Choose... lists the world's biomes with their names. Expected: "in biome Desert".
4. Experience level: Expected: "level 5 or higher".
5. Near a place: the X, Y, Z and dimension are filled in with your position. Walk somewhere else and press Use my position. Expected: the fields update. Expected list text: "within 16 blocks of X, Y, Z in minecraft:overworld".
6. On joining: Expected: "on joining".
7. Type an invalid ID (for example `Not An ID`) or clear a number. Expected: no preview line and Done is greyed out.
8. Add 8 conditions to one reminder. Expected: Add condition is then greyed out.

### Firing, toasts and the welcome screen

1. With the diamond reminder, collect 3 diamonds. Expected: a "Note to Self" toast with the message. The list now shows "[Fired]".
2. Select it and press Re-arm. Expected: "[Waiting]" again. Drop the diamonds and pick them up. Expected: the toast again.
3. Create a repeating reminder: set Fires to "Every time" (a cooldown box appears; set it to 1 minute) with "In a dimension: the Nether". Expected: it shows as "[Repeats]" and behaves as in the M4 cooldown test.
4. Press Turn off on a reminder. Expected: "[Off]", greyed message, and it no longer fires. Press Turn on while its conditions are true (for a repeating reminder). Expected: it fires at the next check.
5. Create an On joining reminder (Fires: Once). Leave and rejoin. Expected: the welcome screen opens (even with no goal or pinned notes) with a purple "Reminder" card at the top showing the message, and no toast. Close it and rejoin. Expected: no card (one-shot, already seen).
6. Set Welcome screen to `NEVER` in the config and repeat step 5 with a new reminder. Expected: a toast instead of the card. Set it back to `IF_CONTENT`.
7. Delete a reminder (with confirmation). Expected: it disappears, and leaving and checking the world file shows no `firedState` entry for it.

### Short IDs and progress

1. Create a reminder with an item condition and type `stick` (not `minecraft:stick`) in the ID box, count 2. Expected: the preview reads "2 x Stick". Save, then edit the reminder and open the condition. Expected: the ID box now shows `minecraft:stick`. Collect 2 sticks. Expected: the toast.
2. If you still have a reminder saved with a short ID from before this fix, it should now fire as well.
3. Create a reminder with three conditions: 3 diamonds, level 5, and in the Nether. Open it in the editor with no diamonds, level 0, in the Overworld. Expected: each condition is marked "[Not yet]" in red, the diamond one shows "(0/3)", and the heading shows "0 of 3 met (0%)".
4. Close the editor, run `/xp add @s 5 levels`, and reopen it. Expected: the level condition shows "[Met]" in green and the heading "1 of 3 met (33%)".
5. Go back to the Reminders list. Expected: the reminder shows "[Waiting 33%]". Close it, take 3 diamonds and reopen. Expected: "[Waiting 66%]". Live update: in a multiplayer world (which does not pause), stand on dropped diamonds with the list open. Expected: the percentage changes within a second.
6. Add an On joining condition to a reminder. Expected: it has no mark and does not count towards the percentage. A reminder with only an On joining condition shows "[Waiting]" with no percentage.

### /remind

1. Type `/remind ` and press Tab. Expected: suggestions `biome`, `dimension`, `here`, `item`, `level`, `login`, `tag`.
2. `/remind item minecraft:diamond 3 Craft a pickaxe`. Tab completion should suggest item IDs. Expected: "Reminder added: Craft a pickaxe", and the reminder appears in the list as one-shot.
3. `/remind tag minecraft:logs 5 Build a crafting table`, `/remind dimension minecraft:the_nether Bring flint`, `/remind biome minecraft:desert Look for temples`, `/remind level 30 Enchant the sword`, `/remind here 16 Refill the furnaces`, `/remind login Check the wheat farm`. Expected: each is added with the matching condition; `here` uses your current position.
4. `/remind item minecraft:not_a_thing 1 test` and `/remind dimension minecraft:nowhere test`. Expected: a red "Unknown item" or "This world has no dimension" message and nothing added.
5. `/remind level 30` with no message. Expected: Minecraft's usual incomplete-command error.

### Modded world and multiplayer

1. In a world with content mods, pick a modded item, a modded tag and (if the mod adds one) a modded dimension or biome. Expected: they appear in the pickers and fire like vanilla ones.
2. Remove the mod that added an item used by a reminder (or edit the file to use `removedmod:widget`). Rejoin. Expected: the list shows "unknown item (removedmod:widget)", nothing fires, there are no errors, and the reminder is kept.
3. Join a server without the mod and repeat the diamond test. Expected: the same behaviour as in singleplayer.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.1.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (150 tests) | Run by Claude Code. Rerun after the short ID fix and progress display |
| 2026-11-28 | 0.1.0 | Dev client, singleplayer | Pass | Reported by author, including Short IDs and progress |
| 2026-11-28 | 0.1.0 | All the Mods 10 (NeoForge 21.1.266) | Pass | Reported by author |
| | 0.1.0 | Multiplayer server without the mod | Not run | The author does not play on servers. Still to test |

## M6: Hardening

Automated: `./gradlew build` runs 150 `core` tests.

### Soak test (needed for 1.0.0)

1. Play your real world with the release jar for at least a week, using notes and reminders normally.
2. At the end of each session, search `logs/latest.log` (and older logs in `logs/`, which are gzipped) for `notetoself` and `Note to Self`. Expected: only the start-up line (`Note to Self 0.9.0 loaded`) and the "loaded notes for ..." lines; no `WARN` or `ERROR` lines from the mod.
3. Note any slowdown, odd behaviour or lost notes.

### Second large modpack

1. Install the jar in a second large pack (hundreds of mods), for example another All the Mods or a Create-based pack. Run the M5 "Firing, toasts and the welcome screen" section with a modded item and a modded dimension.
2. Check Controls for conflicts on N and Shift + N (shown in red).

### Server safety

1. Put the jar in the `mods` folder of a NeoForge 1.21.1 dedicated server by mistake and start it. Expected: the server starts normally; the mod is listed but does nothing, and there is no error from it.
2. Join that server with the mod on your client. Expected: no "mod mismatch" message; the mod works as on any other server.

### Picker performance

1. In All the Mods 10, open a reminder, Add condition, Choose.... Expected: the first opening in a session may pause briefly; close it and open it again. Expected: it opens straight away. Search still finds items by name and ID.
2. Leave and rejoin the world, and change the game language once. Expected: the picker still works, and after a language change the names appear in the new language.
3. Optional: run `/spark profiler` for two minutes of normal play and check the share of time under `io.github.bpickering2108.remindme`. Expected: close to zero.

### Failure handling

1. With the dev client, close the game while a world is open (the window's close button). Reopen and rejoin. Expected: notes are intact.
2. Make the world's file in `notetoself/worlds/` read-only in Windows (Properties, Read-only), join, add a note and leave. Expected: no crash; one warning in the log about saving; the note is not saved. Clear Read-only afterwards.

### Results

| Date | Version | Environment | Result | Notes |
| --- | --- | --- | --- | --- |
| 2026-11-28 | 0.9.0 | `./gradlew build` on Windows 11, JDK 21 | Pass (150 tests) | Run by Claude Code |
| | 0.9.0 | Soak test, author's world | Not yet run | |
| | 0.9.0 | Second large modpack | Not yet run | |
| | 0.9.0 | Dedicated server | Not yet run | |
| | 0.9.0 | Failure handling | Not yet run | |
