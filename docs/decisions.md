# Decisions

Significant decisions for Remind Me!, with the date and the reason. Newest entries go at the bottom of each section. Anything that changes the data format, public behaviour, dependencies or project structure is recorded here.

## M0: Target and project identity (2026-11-27)

| Decision | Value | Reason |
| --- | --- | --- |
| Minecraft version | 1.21.1 | Chosen by the author; it is the version their main modpacks use. |
| Loader | NeoForge 21.1.267 | Chosen by the author. 21.1.267 is the version pinned in the official NeoForge 1.21.1 ModDevGradle MDK at the time of setup. |
| Mappings | Mojang official mappings, plus Parchment 2024.11.17 for 1.21.1 | Mojang names are the NeoForge default. Parchment adds parameter names and javadoc at build time only; it is not a runtime dependency. |
| Java version | 21 | Dictated by Minecraft 1.21.1, which ships Java 21 to players. Gradle's toolchain support (foojay resolver) downloads JDK 21 automatically if it is not installed. |
| Mod ID | `remindme` | Short, lowercase, matches the NeoForge regex `[a-z][a-z0-9_]{1,63}`. |
| Base package | `io.github.bpickering2108.remindme` | Reverse-domain name based on the author's GitHub account. `core` code lives in `io.github.bpickering2108.remindme.core`. |
| Licence | All Rights Reserved | Chosen by the author. See `LICENSE`. |
| Display name | Remind Me! | Working title from the brief. Can be renamed before release by changing `mod_name` and `RemindMeCore.MOD_NAME`. |

## M0: Build and project structure (2026-11-27)

- **Template.** Started from the official NeoForge MDK for 1.21.1 (`NeoForgeMDKs/MDK-1.21.1-ModDevGradle`), using ModDevGradle 2.0.148 and Gradle 9.2.1 as pinned there.
- **Modules.** A Gradle multi-project build:
  - `core`: plain `java-library`, no Minecraft or NeoForge on its classpath, so a forbidden import fails to compile rather than relying on discipline.
  - `neoforge`: the ModDevGradle project. It depends on `core` and copies `core`'s compiled classes into the single mod jar. Both source sets are registered as one mod so the dev client sees `core` classes.
  - The architecture sketch in `CLAUDE.md` showed a `logbook/` parent directory; the repository root plays that role instead.
- **Versioning.** Semantic versioning. Pre-release builds use `0.x.y`; `1.0.0` is reserved for the M7 release.
- **Client-side only.** The entry point is `@Mod(value = "remindme", dist = Dist.CLIENT)`, so it never runs on a dedicated server, and the NeoForge and Minecraft dependencies are declared `side="CLIENT"`. The older `displayTest="IGNORE_ALL_VERSION"` key was checked and is not handled anywhere in NeoForge 21.1.267 or FML 4.0.45: since NeoForge's network rewrite, client and server compatibility is negotiated per registered network payload, and this mod registers none. So it never stops a player joining a server. "Client-side only" for launchers is declared on the Modrinth and CurseForge listings (M7).
- **CI.** GitHub Actions builds and tests on every push and pull request and uploads the jar as an artefact.
- **Project folder name.** The local folder was originally `Remind-Me!`. A path containing `!` followed by a separator breaks Java's `jar:` URLs, and the NeoForm recompile step fails with a missing `output.jar`. The same project builds cleanly from a path without `!`. Fix: the author renames the folder to `Remind-Me`.
- **Branching.** `main` holds approved work only. Each task is done on a branch and merged by pull request after the author's review. `main` started with one commit containing the planning documents (brief, milestones, roadmap, CLAUDE.md) so there was a base for the first pull request.

## M0: Dependencies (2026-11-27)

| Dependency | Scope | Shipped in the jar? | Reason | Status |
| --- | --- | --- | --- | --- |
| NeoForge 21.1.267 | compile and runtime | No (provided by the loader) | The loader. | Locked |
| Gson | compile (M1 onwards) | No (shipped with Minecraft) | JSON storage, as required by `CLAUDE.md`. | Locked |
| JUnit Jupiter 5.11.4 (via BOM) and JUnit Platform Launcher | `core` tests only | No | `CLAUDE.md` requires unit tests for every `core` behaviour, and JUnit 5 is the standard Gradle test framework. It costs nothing at runtime. | Proposed in the M0 pull request; approve or reject there |

## M1: Storage and world identity (2026-11-28)

Agreed with the author before implementation.

| Decision | Value | Reason |
| --- | --- | --- |
| Storage location | `<game dir>/remindme/worlds/<key>.json` | One layout for singleplayer and multiplayer, never writes inside a world save, and everything is in one folder the player can back up. Deleting a world in game leaves its notes behind (harmless, and recoverable). |
| Singleplayer world key | `sp-` plus the save folder name | Renaming a world in the game's Edit World screen keeps its notes, because that changes the display name, not the folder. Renaming the folder by hand, or copying the world, starts a fresh notebook. No files are written into the save. |
| Multiplayer world key | `mp-` plus the normalised server address | Normalisation: trim, lower case, remove a trailing dot, remove the default port `25565`. A non-default port is kept, because one host can run several servers. |
| Config | NeoForge `ModConfigSpec` (`config/remindme-client.toml`), wired up when first used (M3) | Gets NeoForge's built-in config screen and range validation for free. `core` has a plain `Config` record that the adapter fills in and validates. |

Further details, decided while implementing:

- **File names.** The key is the file name. Characters outside `A-Z a-z 0-9 . _ -` are percent-encoded as UTF-8 bytes (`New World` becomes `sp-New%20World.json`), so two different names can never share a file, and the prefixes mean no key is a reserved Windows name.
- **Known limits of the multiplayer key.** Changing a server's address (or connecting by IP instead of name) starts a fresh notebook; the player can rename the file by hand to carry notes over. LAN worlds use a random port each time, so each LAN session gets a new key. Realms is not handled specially. To revisit in M6 if it matters in practice.
- **Format.** Pretty-printed JSON, UTF-8, no HTML escaping, so the file is readable and editable in a text editor. Timestamps are ISO-8601 strings in UTC (`2026-11-28T10:15:30Z`); epoch milliseconds are also accepted on reading. Conditions are objects with a `type` field. Item tags are item IDs with a leading `#` (`#c:gems/diamond`), the same convention as Minecraft commands. The full format is in `docs/data-format.md`.
- **Schema version.** `schemaVersion` is 1. A file without it is read as version 1, so hand-written files load. A file with a higher version than the running mod understands is shown as empty and never overwritten.
- **Migrations** work on raw JSON (one step per version) so old formats need no model classes. Before a migrated file is first overwritten, the original is kept as `<key>.json.v<old version>`.
- **Saving.** Debounced by 500 ms on a single background daemon thread; `flush()` writes immediately and is called on load and on close (the adapter will also call it when leaving a world). Each write goes to `<key>.json.tmp`, is flushed to disk, the current file is copied to `<key>.json.bak`, then the temporary file is renamed over the original (atomically where the file system supports it).
- **Damaged files.** A file that cannot be parsed is moved to `<key>.json.corrupt-<UTC timestamp>` (never deleted) and the `.bak` is tried; if that is also damaged it is moved aside too and a fresh notebook starts. A single unreadable condition becomes an "unknown" condition that keeps its original JSON and is written back unchanged, so one bad entry does not cost the whole file. Unknown fields are ignored. Missing fields get defaults, and duplicate IDs are replaced.
- **Read-only safety.** Saving is only allowed for a world key that was loaded as writable. A file from a newer version, or one that could not be read (for example locked by another program), is never overwritten in that session.
- **Logging from core.** `core` has no logging library. It reports through a small `Reporter` interface that the adapter implements with the loader's logger, and warnings are de-duplicated per cause.
- **Gson.** Compiled against 2.10.1, the version Minecraft 1.21.1 ships (from its version manifest). `compileOnly` in `core`, so it is never bundled.

## M2: Notebook UI and capture (2026-11-28)

Agreed with the author before implementation:

| Decision | Value | Reason |
| --- | --- | --- |
| Default keybinds | N opens the notebook, Shift+N opens quick capture | Easy to remember, and N is unused in vanilla. Both are in a "Remind Me!" category in Controls and only work in game (`KeyConflictContext.IN_GAME`), so typing N in chat or a text box does nothing. NeoForge fires the plain N binding only when no modifier binding matches, so Shift+N does not also open the notebook. In a big pack N may clash with another mod; Controls shows the clash and the player can rebind. |
| Editing | Notebook screen with the goal box, the note list and buttons; a separate full-size editor screen for one note | Simple, and works at small window sizes, large GUI scales and with long text. |

Further details, decided while implementing:

- **Order and pins.** The list shows notes in the player's order (`order` field). Pinned notes are marked "[Pinned]" but not moved; pinning only affects the login screen (M3). After any change, `order` is renumbered `0, 1, 2, ...`.
- **Text limits.** Notes are cut at 4000 characters, the goal at 200, quick capture at 256 (the chat limit, matching `/note`). Text is trimmed and line breaks are stored as `\n`. The goal is a single line. Blank notes are never saved. No format change: the limits are applied when text is entered, and longer text in a hand-edited file is kept as is until that note is edited.
- **Saving.** Every change goes through `NotebookSession`, which schedules a debounced save (500 ms). The session is flushed when leaving a world and when the game shuts down (`GameShuttingDownEvent`), so closing the window does not lose recent edits. The goal is saved as it is typed.
- **Read-only worlds.** When the world's file could not be safely loaded (newer schema version, or unreadable), the notebook shows a red message, all editing is disabled and `/note` is refused. Nothing is written for that world in that session.
- **Pausing.** The notebook and editor pause a singleplayer game, like other menus. Quick capture does not, like the chat box.
- **`/note`.** A NeoForge client command, so it works on servers without the mod. If a server has its own `/note` command, the client command takes priority while Remind Me! is installed.
- **Delete** asks for confirmation; there is no undo.
- **Cancel or Escape in the editor** discards unsaved changes without asking.

## M3: Login screen (2026-11-28)

Agreed with the author before implementation:

| Decision | Value | Reason |
| --- | --- | --- |
| Tutorial | A tutorial card on the first join of each new world, with a "Don't show again" button that turns it off everywhere (also the `showTutorial` config option) | Helpful at first, never nagging later. |
| Dismissing | Escape or Close dismisses the screen; the notebook key (N by default, modifier included) dismisses it and opens the notebook. Every other key is ignored. | Nothing is dismissed by accident, and the player is never trapped. |
| Pausing | The welcome screen pauses a singleplayer game, like other menus | The world waits while the player reads. Multiplayer never pauses. |

Further details, decided while implementing:

- **New world.** A world is "new" when it has no file in `remindme/worlds/` (status `NEW`). On that first join the empty notebook is saved straight away, so the next join knows the world has been seen, even if the player never writes a note. A world whose damaged file was replaced by a fresh notebook is not new. No change to the data format.
- **When it opens.** On login the mod sets a flag; on each client tick it checks the flag (one boolean while nothing is pending). It opens the screen once the player and level exist and no other screen is open, so it waits for the terrain loading screen, the death screen and any screen another mod opens on join. Leaving the world clears the flag.
- **Cards.** `core` builds the cards as plain data (`core.login.Card`): tutorial, goal, pinned notes in the player's order, then one card holding every unpinned note, collapsed until the player presses Show notes. The adapter turns each card into a title, body paragraphs and an accent colour (`CardView`) and draws them all the same way in a scrolling list, so a new card kind (fired reminders in M5, the v2 summary) only needs a new case in `CardView`.
- **"Only if something to show"** (`IF_CONTENT`, the default) counts the tutorial, the goal and pinned notes. Unpinned notes alone do not open the screen. `ALWAYS` opens it even with nothing to show, with a short message. `NEVER` also hides the tutorial.
- **Config.** NeoForge `ModConfigSpec`, file `config/remindme-client.toml`, edited in game with NeoForge's built-in config screen (Mods, Remind Me!, Config). Options so far: `loginScreen` (`ALWAYS`, `IF_CONTENT`, `NEVER`) and `showTutorial`. The reminder options in `core.model.Config` (toast duration, check interval) are added to the file when they are first used (M4 and M5). The config screen shows the mode names as written, because `LoginScreenMode` lives in `core` and cannot implement NeoForge's `TranslatableEnum`; the option's tooltip explains each value.

## M4: Reminder engine (2026-11-28)

Agreed with the author before implementation:

| Decision | Value | Reason |
| --- | --- | --- |
| Cooldown | A repeating reminder whose conditions become true during its cooldown skips that transition. It fires on the next false-to-true transition after the cooldown. | Predictable: staying somewhere never fires a reminder on its own. |
| Proximity | Straight-line (sphere) distance from the player's feet to the centre of the saved block, in the same dimension | What "within R blocks" says. Mining far below a base is not near it. |

Further details, decided while implementing:

- **Edge detection.** A reminder fires when its conditions go from not met to met. Whether they were met at the last check (`lastMet`) is saved with the world, so leaving while they hold and rejoining does not fire again. A reminder with no conditions, or with an unknown condition, never fires.
- **One-shot** reminders fire once and then never again until re-armed (re-arming arrives with the editor in M5). **Repeating** reminders use real time for the cooldown, saved as `lastFiredAt`, so it carries across sessions. If the clock goes backwards past `lastFiredAt`, the cooldown counts as over, so a reminder cannot get stuck.
- **On login** holds only during the login check, so with the default one-shot policy it means "next time I join", and with a repeating policy "every time I join". It combines with other conditions, for example "on login and in the Nether".
- **Inventory** counts the main inventory, hotbar, armour and offhand. Items inside shulker boxes, bundles or backpacks are not counted. A count below 1 means at least 1. Tags are only counted when a reminder uses them.
- **When checks run.** The login check runs when the welcome screen would open: the player is in the world and no screen is open, so the server has sent the inventory. After that, a check runs when the client inventory's change counter moves (at most every 5 ticks), and otherwise every `checkIntervalTicks` (default 20, once a second). While nothing is due a tick costs a couple of integer comparisons, and no snapshot is built while there are no enabled reminders. Some inventory changes do not move the counter (for example a stack shrinking in place); the regular check catches those.
- **Delivery.** Each fired reminder shows a vanilla-style system toast titled "Remind Me!" for `toastDurationSeconds` (default 5, scaled by the game's Notification Time option), and is then marked as seen. Toasts queue, so several reminders firing at once are all shown. M5 adds welcome-screen cards for reminders that fire at login.
- **Read-only worlds.** If a world's file could not be loaded safely (newer version or unreadable), reminders are not checked, because their state could not be saved.
- **Config.** `toastDurationSeconds` (1 to 30) and `checkIntervalTicks` (5 to 200) are now in `config/remindme-client.toml` and the in-game config screen.

## M5: Reminder UI and delivery (2026-11-28)

Agreed with the author before implementation:

| Decision | Value | Reason |
| --- | --- | --- |
| `/remind` syntax | One subcommand per condition type: `item <item> <count>`, `tag <tag> <count>`, `dimension <id>`, `biome <id>`, `level <n>`, `here <radius>`, `login`, each followed by the message. Each adds an enabled one-shot reminder. | Brigadier gives tab completion from the live registries and clear errors. Repeating reminders and several conditions use the editor. |
| Entry point | A Reminders button on the notebook screen. No new keybind. | Nothing new to conflict with other mods' keys. |

Further details, decided while implementing:

- **Screens.** Reminder list (status, message and conditions per row; New, Edit, Delete with confirmation, Turn on or off, Re-arm, Done), reminder editor (message, condition list, firing policy, Save and Cancel) and condition editor (a Type button, then that type's fields). The editor keeps a draft, so Cancel or Escape discards changes. The list refreshes while open, so a reminder that fires shows "[Fired]" straight away.
- **Pickers.** One searchable picker for items and item tags (from the registries, so every installed mod's items are included), dimensions (from the server's level list) and biomes (from the world's biome registry). Search matches the ID or the displayed name. At most 500 rows are shown at once, with a note to type more, so very large modpacks stay responsive. The ID boxes also accept typed IDs, including ones that do not exist (for a mod you plan to add back), while `/remind` refuses unknown IDs to catch typos.
- **Limits.** Messages are one line of at most 256 characters (they are shown in a toast). At most 8 conditions per reminder. Counts, levels and radii are 0 to 1,000,000 (counts and radii at least 1); coordinates within the world border range. The cooldown is entered in whole minutes (stored in seconds, at most one year).
- **Re-arming.** Saving a reminder with different conditions or a different firing policy clears its firing state, because the old state described other conditions. Changing only the message keeps it. Re-arm clears it on request. Turning a reminder on forgets whether its conditions held, so it fires at the next check if they hold now (a fired one-shot reminder still needs Re-arm). A new reminder whose conditions already hold fires at the next check.
- **Short IDs.** Minecraft reads an ID without a namespace as `minecraft:` (`stick` is `minecraft:stick`). The editor now saves IDs in that full form, and the engine compares IDs in full form too, so reminders saved with a short ID before this fix also work. Found by the author in M5 testing (2026-11-28). No change to the data format.
- **Progress** (requested by the author during M5 testing, 2026-11-28). The reminder list shows, for reminders still waiting to fire, the percentage of their conditions that hold right now, for example "[Waiting 50%]". The editor marks each condition "[Met]" or "[Not yet]", shows "have/need" counts for item conditions, and shows "1 of 2 met (50%)" by the conditions heading. "On joining" conditions only hold at the moment of joining, so they are left out of the percentage and have no mark. Progress is recalculated once a second while these screens are open, from the same snapshot the reminder engine uses. The percentage counts whole conditions (2 of 3 diamonds is still "not met"); the item count shows the partial progress.
- **Delivery.** Reminders that fire during play show a toast (M4). Reminders that fire in the login check, or that fired earlier without being seen, appear as purple "Reminder" cards at the top of the welcome screen (after the tutorial) and count as seen when it closes. A fired reminder is a reason to open the screen under `IF_CONTENT`. If the screen does not open (`NEVER`), they are shown as toasts instead.

## NeoForge version range (2026-11-28)

Found by the author: All the Mods 10 ships NeoForge 21.1.266, and the mod refused to load because it required 21.1.267 or newer. The MDK template sets the minimum to the exact version the mod is built against, which is stricter than needed.

| Decision | Value | Reason |
| --- | --- | --- |
| Build version | `neo_version=21.1.267` (unchanged) | Latest fixes in development. |
| Accepted at runtime | `neo_version_range=[21.1.1,)`, any NeoForge 21.1 build | The mod compiles unchanged against NeoForge 21.1.1, the first 21.1 release, so every NeoForge API it uses exists in all 21.1 builds. Modpacks often lag behind the latest NeoForge build. |

Compiling against 21.1.1 shows the APIs exist; it does not prove identical behaviour in every build. Only 21.1.267 (dev client) and the versions used in real modpack tests are tested in game. Before raising the minimum, or after using a NeoForge API not used before, check it still compiles with `./gradlew :neoforge:compileJava -Pneo_version=21.1.1`.

## M6 and M7: Beta release (2026-11-28)

Agreed with the author:

| Decision | Value | Reason |
| --- | --- | --- |
| Release plan | Publish 0.9.0 as a Beta on 2026-11-28, before M6's one-week soak test. 1.0.0 follows when the soak test passes. | The author wants the mod public now; a beta version number and release type keep 1.0.0 meaning "soak tested", as M6 and M7 require. |
| Platforms | CurseForge and Modrinth, same jar and text (`docs/listing.md`). The author uploads; Claude cannot log in. | Reach both audiences. |
| Modpacks | All Rights Reserved is kept, with a written permission in LICENSE to include the unmodified jar in any modpack, provided it comes from the official CurseForge or Modrinth page. | Pack makers look for explicit permission; this gives it without opening the code licence. |

M6 work done for the beta:

- **Failure handling.** Every event handler, command, screen tick and render method catches `RuntimeException` and `LinkageError`, logs once per cause and carries on. Per-tick handlers use a plain try/catch rather than a lambda, so the normal path allocates nothing. If a regular reminder check fails, checks pause until the player next joins a world ("log once and disable the feature").
- **Per-tick cost.** Reviewed every per-tick path: the key handler, the welcome-screen trigger and the reminder checker do a few field reads and integer comparisons when nothing is due, with no allocation. Snapshots are built at most once a second (or on inventory change, at most every 5 ticks) and only when there are enabled reminders. Screens recalculate progress once a second.
- **Config.** All options are range-checked by NeoForge and again by `Config.validated()`; defaults are unchanged.
- **Accessibility.** All screens use vanilla widgets, so Tab and arrow keys move between them, Enter activates, Escape closes, and list rows have narration text. Text uses the vanilla font at the player's GUI scale. The only default keys are N and Shift + N; no conflict was seen in All the Mods 10, and both can be rebound.
- **World identity cases** (rename, delete, server address change) behave as decided in M1 and are now explained in the README FAQ.

Still open before 1.0.0: the one-week soak test, a second large modpack, a dedicated server with the jar installed by mistake (it should start and ignore the mod), and the multiplayer checklists.

## Picker performance (2026-11-28)

Agreed with the author after a code review for optimisations.

- **Item and tag list cache.** `GameIds.itemsAndTags()` builds its list (an entry, icon, translated name and search text for every item and tag) once and keeps it until the player joins or leaves a world, or changes language. Tags are reset on join because the server sends its own tags. In large packs this list has tens of thousands of entries. Dimensions and biomes are short lists and are still read fresh each time.
- **Drawing.** Picker and reminder list rows keep their text cut to the current width, and work it out again only when the width or the status changes, so drawing a row allocates nothing. Search text is worked out once per entry instead of on each opening.
- Not changed, because the gain is negligible: the reminder snapshot (41 slots, at most once a second), the picker search (a linear scan per keystroke) and the firing-state copy in each check. To be confirmed with a profiler (Spark) in M6.

## Rename to Note to Self (2026-11-28)

"Remind Me!" is already the name of another mod, so before the first public release the author renamed the project. Several "Where Was I?" and generic "Notes" and "Reminders" mods also exist; "Note to Self" had no Minecraft mod with that name (only a 2014 Bukkit plugin, NoteToSelf).

| Decision | Value | Reason |
| --- | --- | --- |
| Name | Note to Self | Says what the mod does; free on CurseForge and Modrinth as far as a search shows. |
| Scope | Full rename: display name, mod ID `notetoself`, jar `notetoself-<version>.jar`, config `config/notetoself-client.toml`, notes folder `<game dir>/notetoself/worlds/`, translation keys and asset namespace `notetoself`, keybind category, logo file, documents. | Nothing is published yet, so there are no players' files to migrate. |
| Kept | Java package `io.github.bpickering2108.remindme`, Maven group, class names `RemindMeCore` and `RemindMeClient`, the GitHub repository name `minecraft_remind-me`, the `/remind` and `/note` commands, and the history in this file. | Players never see the package or classes; renaming them is churn with no benefit. The commands describe what they do. The repository can be renamed on GitHub at any time (GitHub redirects the old address). |

Update (2026-11-28, after the 0.9.0 release): the author renamed the GitHub repository to `minecraft_note-to-self`. Links in the mod metadata and documents now use the new address; GitHub redirects the old one.

Earlier entries in this file use the old name and paths (`remindme`, `remindme/worlds/`, `remindme-client.toml`); read them as `notetoself`. No data format change, so `schemaVersion` stays 1.

## Open questions (to settle in later milestones)

- None at the moment.
