# Note to Self: Milestones (v1.0)

Estimates assume Claude Code does most of the typing and the author playtests each milestone. "Weekend" means roughly one focused weekend. Realistic total to a releasable v1.0: **about 5 to 7 weekends**. A version the author can use personally exists after M5.

General rules for every milestone:
- Work on a branch, commit when acceptance criteria pass, tag the milestone (`m1-done`, and so on).
- Update the **Status** section of `CLAUDE.md` at the end.
- Pure logic gets unit tests. Anything touching Minecraft classes gets a manual test note in `docs/testing.md`.
- No milestone is done until `./gradlew build` and the tests pass from a clean checkout.

---

## M0: Decisions and skeleton (about 1 evening)

**Goal:** an empty mod that loads, with the key decisions recorded.

Tasks:
- Decide and record in `docs/decisions.md`: Minecraft version, loader (Fabric or NeoForge), mappings, Java version, mod ID, package name, licence.
  - Pick the version and loader that your main modpacks actually use. Check what is current before committing.
- Start from the loader's official example or MDK template.
- Set up the Gradle structure: `core` (pure Java, no Minecraft imports) plus one loader module.
- Mod loads in the dev client and in a real modpack instance (hello-world log line).
- Mark the mod client-side only in metadata.
- CI build on push (GitHub Actions) producing a jar.

**Done when:** the jar loads in a real modpack, logs one line, and CI is green.

---

## M1: Data model and storage (about 1 weekend)

**Goal:** a tested, crash-safe persistence layer in `core`.

Tasks:
- Model: `Note`, `Reminder`, `Condition` (sealed types), `WorldData`, `Config`.
- JSON via Gson (already shipped with Minecraft, so no new dependency) with a top-level `schemaVersion`.
- Migration framework with at least one test migration.
- Atomic saves (write temp file, then rename), debounced, plus a `.bak` of the previous good file.
- Tolerant loading: unknown fields ignored, corrupt file moved aside and a fresh one started, never an exception to the caller.
- World key scheme: singleplayer by save folder identity, multiplayer by normalised server address. Document the rules and the rename behaviour.
- Item, tag, dimension and biome references stored as plain ID strings.

**Done when:** unit tests cover round trip, migration, corrupt file recovery, and concurrent save requests; no Minecraft types appear in `core`.

---

## M2: Notebook UI and capture (about 1 weekend)

**Goal:** the player can create and manage notes in game.

Tasks:
- Keybind opens the notebook screen (list of notes, vanilla-styled).
- Create, edit, delete, pin, reorder.
- Quick-capture keybind with a single-line text box.
- `/note <text>` client command.
- "Current goal" field.
- Data loads on world join and saves on edits and on leaving the world.

**Done when:** notes persist across restarts in singleplayer and on a multiplayer server, with no crash on any screen interaction (including resizing the window and very long text).

---

## M3: Login screen (about half a weekend)

**Goal:** the welcome-back experience.

Tasks:
- Card-based screen: goal, pinned notes, then other notes (collapsed).
- Shown on world join per config (always, only if something to show, never).
- Dismiss with Escape or any configured key; never blocks input beyond that.
- Card rendering is generic so new card types can be added (v2 hook).
- Tutorial page is shown when joining a new world

**Done when:** joining shows the screen correctly on first join, on rejoin, and on a world with no notes (shows nothing by default).

---

## M4: Reminder engine (about 1 weekend)

**Goal:** the logic, fully tested without launching the game.

Tasks:
- `PlayerSnapshot` (plain data: inventory counts by item ID, resolved tag membership, dimension ID, biome ID, XP level, position) built by the loader adapter.
- Condition evaluators as pure functions of `(Condition, PlayerSnapshot)`.
- Edge detection so a reminder fires on the transition from false to true, not every check.
- Firing policy: one-shot, repeating with cooldown, and persisted fired state.
- Evaluation trigger: on inventory change and on a throttled interval (default about once per second), not every tick.
- Adapter that builds the snapshot from the client player safely (null checks, world loading states).

**Done when:** unit tests cover every condition type, edge detection, cooldowns and persistence; the diamond pickaxe example works in a manual test.

---

## M5: Reminder UI and delivery (about 1 weekend)

**Goal:** the player can create and receive reminders in game.

Tasks:
- Reminder editor screen: message, condition picker, firing policy.
- Item picker with search over the registry (including modded items) and tag support.
- Dimension and biome pickers from the live registry.
- "Use current position" button for proximity.
- Toast delivery when a reminder fires, plus a card on the login screen for ones that fired offscreen.
- `/remind` command for the simple cases (for example `/remind when 3 minecraft:diamond: craft a pickaxe`, exact syntax to be designed).

**Done when:** the author can create, fire, dismiss, edit and delete reminders of every type in a modded world. This is the personal-use milestone.

---

## M6: Hardening (about 1 weekend, possibly more)

**Goal:** trust it with long-running worlds.

Tasks:
- Test in at least two large modpacks (hundreds of mods) and on a dedicated server.
- Cases: world rename, deleting a world, changing server address, switching profiles, mod removed (reminders referencing missing items must not crash, show as "unknown item").
- Profile idle and active cost; confirm no per-tick allocation in hot paths.
- Defensive wrappers around every event handler; failures log once and disable the feature rather than crash.
- Accessibility pass: readable text sizes, keybind conflicts, controller-friendly dismissal.
- Localisation files (`en_us`, `en_gb`).
- Config validation and sensible defaults.

**Done when:** a one-week soak test in the author's real world produces no errors in the log attributable to the mod.

---

## M7: Release 1.0 (about 1 evening)

Tasks:
- README with feature list, screenshots or a short GIF, installation, config, FAQ ("does it need to be on the server?" No).
- Licence file, `CHANGELOG.md`, semantic versioning.
- Modrinth page (and CurseForge if wanted), correct loader and version tags, client-side only declared.
- Issue templates (bug report asks for mod list, loader, version, log).
- Tag `v1.0.0` and publish.

**Done when:** a stranger can install it from the listing and use it without reading the source.
