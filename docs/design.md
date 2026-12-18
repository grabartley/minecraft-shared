# Design

This is how the shared library is built, versioned and released, and how a mod uses it. Every module and every mod that uses one follows these rules. The reasons behind them are in [ADR 0001](adr/0001-one-repo-of-nested-modules-released-by-tag.md).

## One Repo, Many Modules

All shared code lives in this repo. Each module is a Gradle subproject, and all of them build, test and release together.

There are three kinds of module.

| Kind | Modules | Where it runs |
| --- | --- | --- |
| Runtime | `guns`, `gore`, `config` | In the game, nested inside each mod that uses it |
| Build | `build`, `structures-tool` | Only while a mod is built. Never ships in a jar |
| Plain Java | `common` | Anywhere, since it uses no Minecraft classes |

### Runtime Modules

A runtime module is a small Fabric mod with its own mod id. A mod that uses one nests it inside its own jar with Loom's `include`, so players install the mod and get the module with it.

Runtime modules are never uploaded to Modrinth or CurseForge as projects of their own. Both sites have an "embedded" dependency type, but it can only point at a project hosted on that site. So each mod's store page names the library in words instead.

### Build Modules

A build module runs only while a mod is built: a Gradle plugin, a check, or a tool that writes files. A mod uses it from its build script, and nothing from it ends up in the mod's jar.

### Plain Java Code

Code that uses no Minecraft classes, such as rules, maths and data formats, lives in a plain Java module. The source is the same on every Minecraft line branch, and a fix to it is copied between lines like any other fix. How it reaches a mod's jar is not decided yet.

## Versions

Every version string is `<library version>+<Minecraft version>`, for example `1.4.0+1.21.1`. The library version follows semantic versioning. The part after `+` says which Minecraft line the build is for. Fabric ignores that part when it compares versions. Fabric API versions use the same shape, for example `0.116.12+1.21.1`.

All modules share one version and release together. There is never a `guns` 1.4.0 next to a `gore` 1.3.2.

## Compatibility

Two of our mods can be installed together, each nesting its own copy of the same module. Fabric then loads only one copy: the newest version that both mods accept. The exact rule Fabric uses is being confirmed in issue #2. So a mod must keep working against any newer version of a module within the same major version.

The rules that follow from that:

- A minor or patch release only adds. It never changes or removes anything a mod could use, including saved data and network packets.
- Each mod states the range it accepts in its `fabric.mod.json`, for example `>=1.4.0 <2.0.0`. A mismatch is then a clear error at launch.
- A breaking change means a new major version. Every mod that uses that module is rebuilt against it and released at the same time.

## Releases

Every release is a Git tag. CI builds the tag and publishes every module to this repo's Maven repository.

A mod's Gradle build depends on an exact version, never a branch or a commit. The range in `fabric.mod.json` is a separate check, made when the game starts. Updating a mod to a new library version is a change in that mod's repo, like any other dependency update.

## Minecraft Lines

Each Minecraft line has its own branch, for example `mc/1.21.1`, and each branch publishes its own builds. A fix is made once and then copied to the other lines.

## Local Work

To try a library change in a mod before it is released, point the mod at a local checkout of this repo with Gradle's `includeBuild`. This is for local work only and is never committed.

## What Is Not Used

Mods never pull the library from a Git link. JitPack and Gradle's Git source dependencies are not used.
