# Note to Self: Roadmap (beyond v1.0)

This is the eventual plan. Nothing here is committed until v1.0 is released and used. Ideas land here first, not in the v1 scope.

## Phase overview

| Phase | Theme | Gate to start |
| --- | --- | --- |
| v1.0 | Player-driven notebook and reminders | Briefed (see BRIEF.md, MILESTONES.md) |
| v1.x | Polish and small features from real feedback | v1.0 released |
| v1.y | Additional versions and loaders | Demand, and v1.x stable |
| v2.0 | Automatic activity tracking and "last time you were..." summary | v1 used for several weeks by the author and some feedback gathered |

## v1.x: candidate small features

Pick only what real use or feedback justifies.
- Markdown export of notes (and import) for backup.
- Time-of-day and weather conditions for reminders.
- Global (cross-world) notes scope.
- Simple HUD pin for the current goal.
- OR conditions and grouping for reminders.
- Note categories or tags, and search.
- Mod Menu or in-game config screen integration.
- Additional languages via community contributions.
- Crafting table integration: show relevant notes or reminders (for example "craft a diamond pickaxe") in or next to the crafting screen. Suggested by the author during M5 testing (2026-11-28).

Explicitly avoid: waypoints and maps, cloud sync, sharing between players, anything needing a server component.

## v1.y: versions and loaders

- Keep the `core` module loader-agnostic from day one so adapters stay thin.
- Add the second loader first (same Minecraft version), then additional Minecraft versions in order of modpack popularity.
- Use a multi-loader setup only when the second target is actually wanted. Do not pre-build abstractions for it in v1.
- Each new target needs its own manual test pass in a real modpack.

## v2.0: automatic tracking

### Principle

Do not try to understand what the player is doing. Record generic, mod-agnostic events, then rank them with simple, explainable heuristics. Let the player's own notes and goal override the automation.

### Architecture

1. **Event log:** a capped, local, compact log of timestamped events.
2. **Session builder:** splits the log into sessions and clusters events into "activities" by time window and location.
3. **Scorer:** a pure function that assigns each activity an importance score with a human-readable reason.
4. **Summary card:** a new card type on the existing login screen showing the top few activities, with the reason on demand.

### Events to capture (all via registry IDs, no mod-specific code)

- Inventory diffs (item ID, delta), sampled on change.
- Dimension, biome and structure changes.
- Position samples at a coarse interval (for dwell time and location clustering).
- Blocks broken and placed (counts by ID, not every event).
- Entities killed (counts by ID).
- Advancements gained.
- Containers and block entities last interacted with (ID and position).
- Deaths (location and, if available, cause).

### Scoring signals

- **Dwell:** time spent in an activity cluster.
- **Delta magnitude:** how much changed in inventory or world for that cluster.
- **Novelty:** first visit to a dimension, biome or structure; first-ever item obtained.
- **Rarity:** inverse frequency of the item in the player's own history, plus vanilla item rarity and common tags (ores, ingots) as hints.
- **Unfinished business:** last interacted machine or container; last death location; reminders or notes that mention the same items.
- **Recency:** the last activity before logging off gets a boost.

Weights live in config. Every score carries a "why shown" string so tuning is based on evidence, not guesses.

### v2 milestones (outline)

| Milestone | Outcome |
| --- | --- |
| A0 | Decide event schema, size caps and retention; privacy review (local only, user can clear all data) |
| A1 | Event capture with tests and a performance budget (negligible overhead) |
| A2 | Session and activity clustering, tested on recorded logs |
| A3 | Scoring function with explanations, tested on fixture logs |
| A4 | Summary card on the login screen, opt-in at first |
| A5 | Tuning pass over several real play sessions across at least two modpacks |
| A6 | Release v2.0, with automation toggle and a clear "clear history" control |

### v2 risks

- Log growth: enforce hard caps and downsampling.
- Noise: modpacks with automation (conveyors, machines) generate huge event counts; aggregate rather than record raw events.
- Perceived creepiness: keep everything local, visible and deletable, and document it.
- Usefulness: if the summary is not better than the player's own goal line, simplify rather than add signals.

## Release and maintenance practice

- Semantic versioning; each release has a changelog entry.
- Test every release in a real modpack before publishing.
- Triage issues weekly at most; do not let support dominate the project.
- Review dependencies and loader updates once per quarter.
- Record every significant decision in `docs/decisions.md` with the date and reason.
