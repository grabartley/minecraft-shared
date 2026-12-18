# Minecraft Shared

Shared code and build tooling for the Fabric mods Dogs Unleashed, Hardwired, HeistCraft, Horses Unbridled, Loot Lock, Nightborn, Teleport Effects, Total Storage and Volley. A system that more than one mod uses is written once here.

## Modules

| Module | Kind | Scope |
| --- | --- | --- |
| `guns` | Runtime | Gun shots, falloff, spread, recoil, aiming, ammo and wear on the item, reloading, jams, cleaning, mod slots and the gun data format. See [docs/guns.md](docs/guns.md) |
| `gore` | Runtime | Body state, hit zones, lost limbs, bleeding, wounds, crawling, blood, the gore level option and the body data formats. See [docs/gore.md](docs/gore.md) |
| `config` | Runtime | The per-world server config and its operator commands |
| `common` | Plain Java | Code with no Minecraft classes: rules, maths and data formats, built the same for every Minecraft line |
| `gradle-plugin` | Build | A Gradle convention plugin and the no-comments check for our mods |
| `structures-tool` | Build | The structure template tools used while a mod is built |

A runtime module is a small Fabric mod that a mod nests in its own jar with Loom's `include`. A build module runs only while a mod is built and never ships in a jar.

`test-server` loads every runtime module together for gametests and the dedicated server smoke boot. It is never published.

## Building

The build needs JDK 21. The smoke boot script also needs `jq`.

| Command | What it does |
| --- | --- |
| `./gradlew build` | Checks formatting and Checkstyle, including the no-comments rule, and runs the unit tests of every module |
| `./gradlew spotlessApply` | Fixes formatting |
| `./gradlew :test-server:runGametest` | Runs every gametest with all runtime modules loaded |
| `.github/scripts/server-smoke-boot.sh` | Boots a dedicated server with every runtime module and fails on a crash or a module that did not load |
| `.github/scripts/gametest-failures.sh [report]` | Prints each failed gametest and why, from `test-server/build/gametest-results.xml` by default |
| `.github/scripts/affected-modules.sh <base> <head>` | Prints which modules a change between two commits affects, and which CI jobs it needs. `--all` selects everything |
| `.github/scripts/affected-modules-test.sh` | Tests that script against a small fixture repo |

## Docs

- [`docs/design.md`](docs/design.md): how the modules are built, versioned and released, and the compatibility rules a module follows.
- [`docs/releasing.md`](docs/releasing.md): how to cut a release, and how a mod adds the Maven repository at `https://grabartley.github.io/minecraft-shared` and a module.
- [`docs/standards.md`](docs/standards.md): engineering standards for the library and every mod.
- [ADR 0001](docs/adr/0001-one-repo-of-nested-modules-released-by-tag.md): why the library is one repo of nested modules released by tag.
