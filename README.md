# Minecraft Shared

Shared code and build tooling for the Fabric mods Dogs Unleashed, Hardwired, HeistCraft, Horses Unbridled, Loot Lock, Nightborn, Teleport Effects, Total Storage and Volley. A system that more than one mod uses is written once here.

## Modules

| Module | Kind | Scope |
| --- | --- | --- |
| `guns` | Runtime | Gun shots, falloff, spread, recoil, aiming, ammo and wear on the item, reloading, jams, cleaning, mod slots and the gun data format |
| `gore` | Runtime | Body state, hit zones, severing, bleeding, wounds, crawling, splatter and the gore client option |
| `config` | Runtime | The per-world server config and its operator commands |
| `common` | Plain Java | Rules, maths and data formats that use no Minecraft classes |
| `gradle-plugin` | Build | A Gradle convention plugin, the no-comments check, Checkstyle and reusable GitHub workflows |
| `structures-tool` | Build | Structure template tools used while a mod is built |
| `test-server` | Test | Loads every runtime module together for gametests and the server boot check. Never published |

A runtime module is a small Fabric mod that a mod nests in its own jar with Loom's `include`. A build module runs only while a mod is built and never ships in a jar.

## Building

| Command | What it does |
| --- | --- |
| `./gradlew build` | Checks formatting and Checkstyle, including the no-comments rule, and runs the unit tests of every module |
| `./gradlew spotlessApply` | Fixes formatting |
| `./gradlew :test-server:runGametest` | Runs every gametest with all runtime modules loaded |
| `.github/scripts/server-smoke-boot.sh` | Boots a dedicated server with every runtime module and fails on a crash or a module that did not load |

## Using A Module

Releases are published to the Maven repository at `https://grabartley.github.io/minecraft-shared`. Versions read `<library version>+<Minecraft version>`, for example `1.4.0+1.21.1`, and a mod depends on an exact version. [`docs/releasing.md`](docs/releasing.md#using-a-module-in-a-mod) shows the Gradle and `fabric.mod.json` setup.

## Docs

- [`docs/design.md`](docs/design.md): how the modules are built, versioned and released, and the compatibility rules a module follows.
- [`docs/releasing.md`](docs/releasing.md): how to cut a release and add a module to a mod.
- [`docs/standards.md`](docs/standards.md): engineering standards for the library and every mod.
- [ADR 0001](docs/adr/0001-one-repo-of-nested-modules-released-by-tag.md): why the library is one repo of nested modules released by tag.
