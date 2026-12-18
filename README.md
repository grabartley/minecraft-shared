# Minecraft Shared

Shared code and build tooling for our Fabric mods: Dogs Unleashed, Hardwired, HeistCraft, Horses Unbridled, Loot Lock, Nightborn, Teleport Effects, Total Storage and Volley.

Each module is written once here, so a system that two mods use behaves the same in both.

## Modules

| Module | Ships in a mod jar | What it holds |
| --- | --- | --- |
| `guns` | Yes, nested | Gun shots, falloff, spread, recoil, aiming, ammo and wear on the item, reloading, jams, cleaning, mod slots and the gun data format |
| `gore` | Yes, nested | Body state, hit zones, severing, bleeding, wounds, crawling, splatter and the gore client option |
| `config` | Yes, nested | The per-world server config and its operator commands |
| `common` | Not decided yet | Code with no Minecraft classes: rules, maths and data formats, built the same for every Minecraft line |
| `gradle-plugin` | No | A Gradle convention plugin, the no-comments check, Checkstyle and reusable GitHub workflows |
| `structures-tool` | No | The structure template tools used at build time |

Runtime modules are small Fabric mods that a mod nests inside its own jar with Loom's `include`. They are never published as projects of their own on Modrinth or CurseForge.

## Building

```bash
./gradlew build
```

This checks the formatting of and tests every module. `./gradlew spotlessApply` fixes the formatting. A comment in any Java source fails the build, as in our mods. Gametests and the dedicated server boot are described in [`docs/design.md`](docs/design.md#building-and-checks).

## Using A Module

Each release is a Git tag, published to this repo's Maven repository at `https://grabartley.github.io/minecraft-shared` with a version such as `1.4.0+1.21.1`. A mod's build depends on an exact version. [`docs/releasing.md`](docs/releasing.md) says how to cut a release and how a mod adds the repository and a module.

## Design

[`docs/design.md`](docs/design.md) says how the modules are built, versioned and released, and how a mod uses them. The reasons are in [ADR 0001](docs/adr/0001-one-repo-of-nested-modules-released-by-tag.md).

## Licence

MIT. See `LICENSE`.
