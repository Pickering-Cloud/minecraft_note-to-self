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

## Open questions (to settle in later milestones)

- World key scheme and rename behaviour (M1).
- Exact `/remind` command syntax (M5).
