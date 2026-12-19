# Structures Tool

The `structures-tool` module holds the code a mod uses to write its structure files while it is built. A mod's structure generator builds each structure template in Java, then this module saves it as a gzipped NBT file, writes any JSON beside it, and either syncs the result into the mod's resources or checks it against what the mod ships.

It is a build module. It runs only in the mod's generator, never in the game, and never goes into a mod's jar.

## Adding It To A Mod

The mod's generator lives in its own Gradle project, such as `tools/structures`. That project, not the mod, depends on the module. The plugin adds the Minecraft Shared repository only to the mod's own project, so the generator's project adds it too:

```groovy
repositories {
	exclusiveContent {
		forRepository {
			maven {
				name = 'Minecraft Shared'
				url = 'https://grabartley.github.io/minecraft-shared'
			}
		}
		filter {
			includeGroup 'com.grahambartley.shared'
		}
	}
	mavenCentral()
}

dependencies {
	implementation "com.grahambartley.shared:structures-tool:${shared_version}"
}
```

The module brings Gson with it from Maven Central. The mod's own build and jar do not change.

The JSON and NBT classes use no Minecraft classes, but they live here rather than in `common` because only build tools use them, and nothing in this module ends up in a jar.

## What Is In It

| Package | Classes | What they do |
| --- | --- | --- |
| `nbt` | `Nbt`, `NbtList`, `NbtReader`, `NbtWriter`, `NbtFiles` | Read and write gzipped NBT. `NbtList` keeps a list's element type when the list is empty. |
| `json` | `JsonReader`, `JsonWriter`, `JsonCopy`, `ShortestFloat` | Read and write JSON the way the game's data files are written, with floats in their shortest form. |
| `template` | `Template`, `TemplateSaver`, `Connections`, `BlockState`, `Jigsaw`, `Fixture`, `Exemption`, `Facing`, `Pos` | Build a structure template block by block and save it. |
| `files` | `OutputTree`, `GeneratedFiles`, `GeneratedSync`, `ShippedDiff`, `SameContent`, `OwnedFiles` | Collect what a run writes, sync it into the mod's resources, or check it against what ships. |

## Templates

A `Template` is a box of block states with a namespace and a path, for example `new Template("heistcraft", "vault/customs_house/cold/hall_a", 9, 7, 9)`. Its id is `heistcraft:vault/customs_house/cold/hall_a`, and it saves to `structure/vault/customs_house/cold/hall_a.nbt`.

Block states are strings, such as `minecraft:oak_stairs[facing=north]`. `BlockState.full` adds the `minecraft:` namespace when a state has none.

`set`, `fill`, `air`, `carve`, `shell` and `clearFrom` change blocks. A template keeps its own copy of any block or entity data it is given. `place`, `placeIfEmpty` and `clearData` write or clear one raw cell, without the bounds check, the namespace or the data handling that `set` does. Saving still fails if any block ends up outside the template. `embed` copies another template in at an offset, with its fixtures, exemptions and translation keys, but not its jigsaws or entities. Each cell goes in as `set` places it, so a cell outside the template fails, and a cell keeps no block data the inner template does not give it.

### Jigsaws

`jigsaw` places a jigsaw block and records it. The jigsaw's name, target and pool get the template's namespace when they have none. Its final state always gets a namespace, so `stone_bricks` is saved as `minecraft:stone_bricks`. The game reads both forms as the same block.

- `anchor` places an upward jigsaw that the structure starts from.
- `entrance` places a jigsaw facing out of the cell it stands in, and keeps that cell's block as its final state. It fails with a clear message when the cell is empty.
- `Template.EMPTY` is `minecraft:empty`, the pool and target for a jigsaw that connects to nothing.

### Fixtures, Exemptions And Translation Keys

A `Fixture` marks a block the mod puts somewhere on purpose, such as a door seed or a bell pull. It records the text that block's state must still contain when the template is saved. The mod decides what each kind of fixture is.

An `Exemption` tells one of the mod's own structure checks to skip one cell, and says why. It is saved under `audit_exemptions` only when the template has any.

Translation keys are the text keys a template's blocks or entities use, so the mod can check that each one is in its language files.

### Saving

`TemplateSaver` saves a template to an `OutputTree`. Before it saves, it connects every fence, wall, pane and iron bars to its neighbours, then checks that every block is inside the template and every fixture and jigsaw is still where it was placed. A jigsaw counts as kept only if its cell still holds the same jigsaw with its data. If a check fails, the save fails with the template's path and the cell.

Which blocks a fence or pane connects to depends on which blocks are full. `Connections.vanilla()` knows the vanilla blocks that are not full. A mod with its own partial blocks names them:

```java
TemplateSaver saver = new TemplateSaver(Connections.withPartialBlocks("coffin", "candelabra"));
```

Each name is matched anywhere in a block's id.

## Writing And Checking

`GeneratedFiles` runs the generator in one of two ways. The generator is a function that writes every file to an `OutputTree` and returns a list of problems.

- `write` writes into a scratch folder, then copies each changed file into the mod's resources and deletes files the run no longer writes. It only touches the folders the mod says it owns. If the generator returns problems, nothing is copied.
- `check` writes into a scratch folder and lists every file that differs from what ships, followed by the generator's problems. A mod's build runs it so a template edited by hand, or not regenerated, fails the build.

Both refuse a scratch folder that is the same as, inside or above the folder they write to or check, because each run deletes the scratch folder first.

NBT files count as the same when their contents match after unzipping, so a different gzip header is not a difference. A shipped NBT file that cannot be unzipped counts as different. Every other file must match byte for byte.

## Moving A Mod Onto The Module

HeistCraft and Nightborn each have their own copy of this code under `tools/`. Moving one onto the module is separate work in that mod's repo:

1. Add the repository and dependency above to the generator's project and delete the mod's copies of the classes in [What Is In It](#what-is-in-it). HeistCraft's `tools/door-model` also uses the JSON classes from `tools/common`, so it moves to the module in the same change, or `tools/common` stays until it does.
2. Make the code changes in the table below.
3. Replace the mod's write and check runner with `GeneratedFiles`.
4. Run the generator's write task and commit what changes.

| Mod code | Module code |
| --- | --- |
| `new Template(path, x, y, z)` | `new Template(namespace, path, x, y, z)` |
| HeistCraft's `Template.EMPTY_POOL` | `Template.EMPTY` |
| HeistCraft's `BlockState.NAMESPACE` | A `heistcraft:` constant kept in the mod, or `template.qualify(id)` for an id |
| HeistCraft's `loreKeys()` and `addLoreKeys(...)` | `translationKeys()` and `addTranslationKeys(...)` |
| HeistCraft's `Fixture.at(kind, pos)` and `Fixture(kind, pos, facing, metal, width, height)` | `Fixture.at(kind, pos, block)` and `Fixture(kind, pos, block, facing, material, width, height)`. The mod's map from fixture kind to block stays in the mod |
| Static `Connections.connect(t)` | `connections.connect(t)` on the mod's own `Connections.withPartialBlocks(...)` |
| Static `TemplateSaver.save(t, out)` | `saver.save(t, out)` on one `new TemplateSaver(connections)` |
| Nightborn's `jigsaw(x, y, z, orientation, name, target, pool, finalState, joint)` | `jigsaw(x, y, z, facing, name, target, pool, finalState, joint, top, 0)`. Nightborn's `up_north` is facing `up` with top `north`, and `east_up` is facing `east` |
| `Template.replace`, `BlockState.withProps` and `NbtList.of` | Not carried over. Only the mods' own tests used them |

For HeistCraft, step 4 rewrites 4 files, the `hall_a` and `hall_b` templates of the customs house in `cold` and `temperate`. Their jigsaws' final states gain the `minecraft:` namespace. Nothing changes in game. Nightborn's files do not change.
