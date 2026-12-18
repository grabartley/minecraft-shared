# ADR 0001: One repo of nested modules, released by tag

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

Our mods share systems. HeistCraft and Nightborn both need guns and gore, several mods have the same per-world config and operator commands, and every mod has a near-identical build script and checks. Each mod kept its own copy, so the copies drifted apart and a fix in one did not reach the others.

The shared code needs one home, a way into each mod's jar, and a release process that does not break a player who has two of our mods installed at once.

## Decision

### Where the code lives

All shared code lives in this one repo, split into Gradle subprojects.

- **Runtime modules** (`guns`, `gore`, `config`) are small Fabric mods, each with its own mod id.
- **Build modules** (`gradle-plugin`, `structures-tool`) run only while a mod is built and never ship in a jar.
- **Code with no Minecraft classes** (rules, maths, data formats) lives in a plain Java module that every Minecraft line builds from the same source.

### How a mod gets a module

A mod nests the runtime modules it uses inside its own jar with Loom's `include`. Runtime modules are never uploaded to Modrinth or CurseForge as projects of their own. Each mod's store page names the library in words, since both sites' "embedded" relation only points at a project on that site.

### Versions and releases

- The version string is `<library version>+<Minecraft version>`, for example `1.4.0+1.21.1`.
- All modules share one version and release together.
- Every release is a Git tag that CI builds and publishes to this repo's Maven repository.
- Mods depend on exact versions, never a branch or a commit.

### Compatibility

Modules are backward compatible within a major version. When two of our mods are installed, Fabric loads one copy of each module, the newest both accept. The rule is confirmed in [How Fabric Picks One Nested Copy Of A Module](../research/nested-module-loading.md). So a minor release only adds and never changes or removes anything.

Each mod states a range in `fabric.mod.json`, for example `>=1.4.0 <2.0.0`, so a mismatch is a clear error at launch. A breaking change means a new major version, and every mod using that module is rebuilt and released together.

### Minecraft lines

There is one branch per Minecraft line, for example `mc/1.21.1`, each publishing its own builds. A fix is made once and copied to the other line.

### Local work

For local work, a mod can point at a checkout of this repo with Gradle's `includeBuild`. This is never committed.

### Not used

Pulling the library from a Git link, with JitPack or Gradle Git source dependencies, is not used.

## Alternatives Considered

- **One repo per module.** Each module would need its own build, CI, release job and version, and a change that touches two modules would need two releases in the right order. One repo keeps one build and one version.
- **Separate store projects for each module.** Players would have to find and install the library themselves. Nesting means installing the mod is enough. Fabric API already nests its own modules the same way.
- **A separate version for each module.** Mods would have to track several versions that must work together. One shared version means one number to update and one set of release notes.
- **Depending on a branch or commit, or a Git link.** A branch moves, so the same build could produce a different jar on a different day. A commit or Git link is built by JitPack or Gradle on another machine, not by our CI. A tag published to our own Maven repository gives every mod the exact bytes CI tested.

## Consequences

- A minor or patch release must not change or remove anything a mod uses, including saved data and network packets, because an older mod may end up running against it.
- Every release publishes every module, even ones that did not change.
- A breaking change in a runtime module means rebuilding and releasing every mod that uses it at the same time.
- Each Minecraft line is its own branch, so a fix has to be copied to every line that needs it.
- Moving a mod onto a module is a separate change in that mod's repo. Until then the mod keeps its own copy.
