# Minecraft Shared

Shared code and build tooling for the Fabric mods Dogs Unleashed, Hardwired, HeistCraft, Horses Unbridled, Loot Lock, Nightborn, Teleport Effects, Total Storage and Volley. A system that more than one mod uses is written once here.

## Modules

| Module | Kind | Scope |
| --- | --- | --- |
| `guns` | Runtime | Gun shots, falloff, spread, bloom, recoil, aiming, scope sway, draw and sprint timing, penetration, inspect and bash keys, ammo and wear on the item, a reload key, an ammo counter, jams, cleaning, gun mods fitted in the inventory, non-lethal rounds, tracers, gun lights, lasers and outline optics, muzzle flashes, casings, impacts, hit marks, camera shake, near misses and echoes, built-in clips, which a mod can replace, for everything a player does with a gun and the gun data format. Needs `controls`, `config`, `animation` and `datafiles`. See [docs/guns.md](docs/guns.md) |
| `animation` | Runtime | Clips that move players in first and third person, blended in and out, seen by everyone nearby and replaceable by resource packs. See [docs/animation.md](docs/animation.md) |
| `gore` | Runtime | Body state, hit zones, lost limbs, bleeding, wounds, crawling, blood, the gore level option and the body data formats. Needs `config`. See [docs/gore.md](docs/gore.md) |
| `config` | Runtime | Settings in sections, their JSON files, operator commands, sync to players and one config screen. See [docs/config.md](docs/config.md) |
| `awareness` | Runtime | How close each watcher is to noticing each player, its events and sync, and the markers, wedges and sounds that show it. Needs `config`. See [docs/awareness.md](docs/awareness.md) |
| `controls` | Runtime | Key bindings from different mods on the same key, where the binding with the most specific conditions, such as holding a gun or a screen being open, gets the press, and the controls screen marks only real ties. See [docs/controls.md](docs/controls.md) |
| `chunks` | Runtime | Whether a chunk's entities are held and shown, so entity lookups can see them, a way for gametests to hide them for a moment, and open ground where a mob can appear at a distance from a player. See [docs/chunks.md](docs/chunks.md) |
| `journal` | Runtime | In-game books made with Patchouli: giving a player their book once and again on request, entries hidden until their advancement is earned, pages a mod draws live, and a plate style for illustrations set per book. See [docs/journal.md](docs/journal.md) |
| `menus` | Runtime | Parts for container screens: a scrolling list of items a player picks from, like the stonecutter's, a slot for what a station makes, a recipe panel for a station, and items that hold other items and fill and empty by clicks like a bundle. See [docs/menus.md](docs/menus.md) |
| `hud` | Runtime | Parts drawn over the world: a ring round the crosshair that fills while a player holds a key, and stingers, a short burst of animation and music for a big moment. See [docs/hud.md](docs/hud.md) |
| `grapple` | Runtime | Pulls a player to a point or up onto a ledge, spares them the fall and draws the rope. See [docs/grapple.md](docs/grapple.md) |
| `skills` | Runtime | Skill trees from data files: experience and points, learning and forgetting, attribute modifiers and named numbers from learned skills, powers with a key bar, cooldowns, clips and cues, a skill screen with a tab and theme for each mod, saving, events, commands and reading a mod's old save. See [docs/skills.md](docs/skills.md) |
| `datafiles` | Runtime | Folders of JSON files in data packs, read again on a reload. A file with a mistake is skipped with an error that names the file and the field. See [docs/datafiles.md](docs/datafiles.md) |
| `predicates` | Runtime | Whether an entity matches a predicate from a data pack, such as one that recognises another mod's state. See [docs/predicates.md](docs/predicates.md) |
| `gametest` | Test | Players for gametests: connected to the test server, placed, given items, read back and removed when the test ends. See [docs/gametest.md](docs/gametest.md) |
| `common` | Plain Java | Code with no Minecraft classes: rules, maths and data formats, built the same for every Minecraft line |
| `gradle-plugin` | Build | The Gradle plugin every mod builds with, including the no-comments check, and the reusable mod CI and release workflows. See [docs/releasing.md](docs/releasing.md#building-a-mod-with-the-plugin) |
| `structures-tool` | Build | The structure template tools a mod uses to write its structure files at build time: NBT, JSON, templates, jigsaws and the write and check runs. See [docs/structures-tool.md](docs/structures-tool.md) |
| `test-support` | Build | The JUnit setup the plugin adds to every mod's unit tests, so a test runs with the game class loader as its context loader. Its `src/minecraft/java` folder holds the extension that starts Minecraft for this repo's own unit tests, and is not in the jar. See [docs/releasing.md](docs/releasing.md#building-a-mod-with-the-plugin) |

A runtime module is a small Fabric mod that a mod nests in its own jar with Loom's `include`. A test module is a small Fabric mod that only a mod's gametests load, and it is never nested in a jar. A build module runs only while a mod is built and never ships in a jar.

`test-server` loads every runtime and test module together for gametests and the dedicated server smoke boot. It is never published.

## Building

The build needs JDK 21.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Checks formatting and Checkstyle, including the no-comments rule, and runs the unit tests of every module |
| `./gradlew spotlessApply` | Fixes formatting |
| `./gradlew :test-server:runGametest` | Runs every gametest with all runtime modules loaded |
| `.github/scripts/server-smoke-boot.sh . :test-server:runServerSmoke test-server/build/server-smoke $(./gradlew -q :test-server:runtimeModIds)` | Boots a dedicated server with every runtime module and fails on a crash or a module that did not load |
| `./gradlew :test-server:showGametestFailures` | Prints each failed gametest and why, from `test-server/build/gametest-results.xml` |
| `.github/scripts/publish-for-check.sh [module]` | Publishes every module, or one, to `build/release-repository` at the version CI checks with. `--version` prints that version |
| `./gradlew -p gradle-plugin/test-mod build` | Builds the test mod with the plugin. Run `.github/scripts/publish-for-check.sh gradle-plugin` first |
| `.github/scripts/affected-modules.sh <base> <head>` | Prints which modules a change between two commits affects, and which CI jobs it needs. `--all` selects everything |
| `.github/scripts/affected-modules-test.sh` | Tests that script against a small fixture repo |

## Docs

- [`docs/design.md`](docs/design.md): how the modules are built, versioned and released, and the compatibility rules a module follows.
- [`docs/releasing.md`](docs/releasing.md): how to cut a release, and how a mod adds the Maven repository at `https://grabartley.github.io/minecraft-shared` and a module.
- [Shared mod standards](https://github.com/grabartley/grabartley-plugins/blob/main/plugins/minecraft-modding/standards.md): engineering standards for the library and every mod.
- [ADR 0001](docs/adr/0001-one-repo-of-nested-modules-released-by-tag.md): why the library is one repo of nested modules released by tag.

## Credits

The `awareness` sounds (`notice_tick`, `notice_tone` and `notice_sting`) were made for this library from generated sine tones by Graham Bartley. They are released under this repo's MIT licence.
