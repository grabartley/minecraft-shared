# How Fabric Picks One Nested Copy Of A Module

Checked on 2026-12-18 against Fabric Loader 0.16.5, the version this repo built with at the time. The resolver files below are unchanged up to Loader 0.20.1, apart from a cleanup in `ModResolver` that does not change which copy is picked.

## The Rule

When two or more copies of one mod id are found, Fabric Loader loads at most one of them. It picks the copy with the highest priority that still lets every loaded mod's `depends` be met.

Priority goes in this order:

1. A copy in the `mods` folder always beats a nested copy, whatever their versions.
2. Between copies at the same level, the higher version wins.
3. If the versions are equal, the copy nested less deeply wins.
4. If that is equal too, the copy inside the higher priority parent wins.

The version ranges in `depends` are hard limits. A copy outside any loaded mod's range is never picked. So the range in a mod's `fabric.mod.json` does limit the choice: Fabric loads the newest copy that every mod accepts. If no copy fits every range, the game stops at launch with an error that names the mod and the range.

The part of a version after `+` is ignored when versions are compared. A pre-release part is not ignored: `1.4.0-beta.1+1.21.1` is older than `1.4.0+1.21.1`.

## Where This Is In The Source

All links point at Fabric Loader's `0.16.5` tag.

- Nested mods are loaded "if possible", not always. Mods in the `mods` folder must load: [ModCandidateImpl.java L156-L158](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModCandidateImpl.java#L156-L158), and the enum's own description in [ModLoadCondition.java L19-L48](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModLoadCondition.java#L19-L48).
- Candidates are sorted by root first, then id, then version from newest, then nesting depth, then parent: [ModPrioSorter.java L151-L180](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModPrioSorter.java#L151-L180).
- The sorted position becomes each candidate's priority, and a pseudo-boolean optimiser does the choosing: [ModSolver.java L55-L69](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModSolver.java#L55-L69).
- A `depends` entry is a hard clause: the mod can only load if a candidate in the range loads: [ModSolver.java L739-L751](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModSolver.java#L739-L751).
- A nested copy can only load if its parent loads: [ModSolver.java L790-L814](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModSolver.java#L790-L814).
- Each "load if possible" candidate gets a weight of minus two to the power of the number of candidates less its rank. A higher placed copy counts for more than every lower one together, so the optimiser always prefers the highest priority copy it can load: [ModSolver.java L816-L829](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModSolver.java#L816-L829).
- At most one candidate per id loads: [ModSolver.java L875-L893](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/discovery/ModSolver.java#L875-L893).
- Versions compare by number and pre-release only, never by the part after `+`: [SemanticVersionImpl.java L253-L314](https://github.com/FabricMC/fabric-loader/blob/0.16.5/src/main/java/net/fabricmc/loader/impl/util/version/SemanticVersionImpl.java#L253-L314).

## Checked In A Running Server

The source reading was checked by booting this repo's `test-server` dedicated server with hand-made mods in its `mods` folder. A probe mod `nestprobe` was built at `1.0.0+1.21.1` and `1.1.0+1.21.1`, and parent mods nested one copy each. Each parent jar holds only a `fabric.mod.json` and its nested jar. The server log's mod list shows which copy loaded.

| Mods installed | Expected | Loaded |
| --- | --- | --- |
| Parent nesting 1.0.0, parent nesting 1.1.0, no ranges | 1.1.0 | `nestprobe 1.1.0+1.21.1`, under the 1.1.0 parent |
| Parent nesting 1.0.0 with `>=1.0.0 <1.1.0`, parent nesting 1.1.0 | 1.0.0 | `nestprobe 1.0.0+1.21.1`, under the capped parent |
| Parent nesting 1.0.0 with `>=1.0.0 <1.1.0`, parent nesting 1.1.0 with `>=1.1.0` | Launch error | "Some of your mods are incompatible with the game or each other!", naming the capped parent and its range |
| `nestprobe 1.0.0` in the `mods` folder, parent nesting 1.1.0 | 1.0.0 | `nestprobe 1.0.0+1.21.1`, as a top-level mod |

To repeat it, build the jars with `jar --create` so each has a manifest. Loom's dev launch reads the manifest of every jar in `mods` and fails without one. Put them in `test-server/build/server-smoke/mods` and delete `test-server/build/server-smoke/eula.txt`, which the smoke boot script writes. Run `./gradlew :test-server:runServerSmoke` and read the `Loading N mods` list. The server stops by itself at the EULA check, after mods are resolved. Remove the probe jars afterwards, or the next smoke boot loads them too.

## What This Means For The Library

- Two mods that nest the same module get the newest copy both accept, as the design expects.
- Every mod must keep working with any newer minor or patch version of a module, since a newer copy from another mod can win.
- A copy a player puts in the `mods` folder wins even when it is older than a nested one. If it is older than a mod's range, the game stops at launch with a clear error. That is the right result, so no extra guard is needed.
- A module's mod id must never be listed in another mod's `provides`. A provided id takes part in the same choice and could replace the real module.
- Beta and alpha releases sort below the stable release of the same number, so a stable copy wins over a pre-release one when both are present.
