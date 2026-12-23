# Design

This is how the shared library is built, versioned and released, and how a mod uses it. Every module and every mod that uses one follows these rules. The reasons behind them are in [ADR 0001](adr/0001-one-repo-of-nested-modules-released-by-tag.md).

## One Repo, Many Modules

All shared code lives in this repo. Each module is a Gradle subproject, and all of them build, test and release together.

There are four kinds of module.

| Kind | Modules | Where it runs |
| --- | --- | --- |
| Runtime | `guns`, `animation`, `gore`, `config`, `awareness`, `controls`, `chunks`, `journal`, `menus` | In the game, nested inside each mod that uses it |
| Test | `gametest` | Only in a mod's gametests. Never ships in a jar |
| Build | `gradle-plugin`, `structures-tool`, `test-support` | Only while a mod is built. Never ships in a jar |
| Plain Java | `common` | Anywhere, since it uses no Minecraft classes |

### Runtime Modules

A runtime module is a small Fabric mod with its own mod id. A mod that uses one nests it inside its own jar with Loom's `include`, so players install the mod and get the module with it.

Runtime modules are never uploaded to Modrinth or CurseForge as projects of their own. Both sites have an "embedded" dependency type, but it can only point at a project hosted on that site. So each mod's store page names the library in words instead. Neither site has a rule against a mod nesting its own library: see [Store Rules For Nesting Our Own Library Jars](research/store-rules-for-nested-jars.md).

Each runtime module's mod id is `gb_` followed by the module name, such as `gb_guns`, as [Names And Mod Menu](#names-and-mod-menu) sets out, and its code lives under `com.grahambartley.shared.<module>`. Mods by other authors could pick a `gb_` id too, so check Modrinth and CurseForge before naming a new module. The root build writes the id into `fabric.mod.json` from `modIdOf`, and `verifyLibraryMetadata` checks it against `LibraryModMetadata.idOf`, so a slip in either one fails the build.

A runtime module that needs another mod, such as `gore` needing GeckoLib to draw, `animation` needing it to read clips and `journal` needing Patchouli to show books, lists it under `depends` and does not nest it. The mod that uses the module depends on it too.

A runtime module can build on another runtime module, as `awareness` builds on `config`. It depends on the other module's project in its `build.gradle` and lists its mod id under `depends` with `${libraryRange}`, which the build fills in with the range from this version up to the next major one. It does not nest the other module. A mod that uses it nests both, at the same version.

#### Public API

Every module has a public API, and mods use nothing else from it. Mods never import, extend or mix into a module's internals. When a mod needs something the API does not offer, add it to the API.

The API and the internals live in separate packages, so an import shows which one it is. The API is the `api` package in `main` and `client.api` in `client`. `controls`, `chunks` and `gametest` came before this layout: their API is the module's own package, `controls.client` included, and their internals are in the `impl` and `mixin` packages below it. A new module uses `api` and `client.api`.

Everything a mod needs is in the API: types, events, registration, every type those name in their signatures, and what a mod needs to test its own use of the module. When a class mixes calls for mods with calls for the module, split it.

`verifyApiSignatures`, part of each module's `check`, reads the built jar and fails when a public or protected class, method or field in an API package names a library type outside the API packages: as a parameter, return or field type, a generic argument, a supertype or a thrown type. It runs `ApiSignatures` from `gradle-plugin`. A new module is covered without any extra step.

### Test Modules

A test module is a small Fabric mod that only a mod's gametests use, such as `gametest`, which makes the test players. A mod puts it on its compile classpath and its dev runs, never nests it and never lists it under `depends`, as [Gametest](gametest.md#adding-it-to-a-mod) shows. The plugin's `verifyNoBundledMods` fails a mod jar that nests it.

The build sets up a test module exactly as it sets up a runtime module, with the same mod id rule, names, checks and publishing, since both are Fabric mods with a `fabric.mod.json`. Below, "runtime module" covers test modules too wherever the build is concerned. A test module's own gametests live in `test-server`, so they never run in a mod's suite.

### Names And Mod Menu

Every module that is a Fabric mod has the id `gb_` followed by its folder name, with dashes turned into underscores, and is named `GB ` followed by its folder name in title case, with dashes turned into spaces: `gb_animation` is `GB Animation`, `gb_awareness` is `GB Awareness`, `gb_chunks` is `GB Chunks`, `gb_controls` is `GB Controls`, `gb_config` is `GB Config`, `gb_gametest` is `GB Gametest`, `gb_gore` is `GB Gore`, `gb_guns` is `GB Guns`, `gb_journal` is `GB Journal`, `gb_menus` is `GB Menus` and `gb_test_server` is `GB Test Server`. Players see the name in Fabric's error screens and in Mod Menu. This is a hard rule for every future module too. The id is also the namespace of the module's assets, data, mixin configs and translation keys, so those use `gb_<name>` as well, and mixin methods and duck interface methods start with `gb<Name>$`, such as `gbGore$`.

Every module also carries the Mod Menu `library` badge and names the same parent, `gb_library`, called "GB Library". Mod Menu hides library mods unless the player turns on its "Show libraries" setting, and then shows one "GB Library" entry that lists every module inside it. The parent is not a real mod: Mod Menu makes one from the details the modules give. A module cannot name a real mod such as HeistCraft as its parent, since several mods can nest the same module and Fabric loads only one copy.

The build sets the name, badge and parent, in `LibraryModMetadata` in `gradle-plugin`, which the root build runs through `writeLibraryMetadata` before `processResources`. A module's own `fabric.mod.json` must not set `name` or `custom`: the build fails, naming the module, if it does. `verifyLibraryMetadata`, part of every module's `check`, reads the built jar and fails if the id is not `gb_<name>` or the name, badge or parent is missing, so a new module gets all of this with no extra step.

### Build Modules

A build module runs only while a mod is built: a Gradle plugin, a check, or a tool that writes files. A mod uses it from its build script, and nothing from it ends up in the mod's jar.

### Plain Java Code

Code that uses no Minecraft classes, such as rules, maths and data formats, lives in a plain Java module. The source is the same on every Minecraft line branch, and a fix to it is copied between lines like any other fix. How it reaches a mod's jar is not decided yet. The one exception is code that only build tools use, such as the NBT and JSON classes in [`structures-tool`](structures-tool.md), which stays in that build module.

## Building And Checks

The Gradle build at the root sets up every module the same way: Java 21, Spotless, Checkstyle with the no-comments rule, JUnit and JaCoCo. The Checkstyle rules live once, in `gradle-plugin/src/main/resources/com/grahambartley/shared/gradle/checkstyle.xml`: this build reads them from there, and the plugin hands the same file to every mod. Runtime modules also get Fabric Loom with split client and server source sets, so code in `main` cannot reach client classes. Versions of Minecraft, Fabric and the tools live in `gradle.properties`, and the Gradle version in `gradle/wrapper/gradle-wrapper.properties`, as set out in [Fabric, Loom And GeckoLib](#fabric-loom-and-geckolib).

The root build cannot apply `gradle-plugin` to its own modules. It builds the plugin, so the plugin does not exist yet when the root build is set up, and the library modules are not mods: they have no `fabric.mod.json`, no store uploads and no runs of their own. The root build sets the same Spotless, Checkstyle, JUnit and JaCoCo rules itself, from the same versions in `gradle.properties` and the same Checkstyle file. `plugin-mod-ci` proves the plugin gives a mod the same checks.

The `build` module from the first plan is named `gradle-plugin`. Gradle writes the root project's own output to `build/`, so a module cannot live in a folder of that name.

`test-server` is a subproject but not a published module. It is a Fabric project that loads every runtime module together, and it runs two checks:

- `./gradlew :test-server:runGametest` runs every gametest with all runtime modules loaded, and fails if any runtime module is missing or loaded at a version other than the library's.
- `.github/scripts/server-smoke-boot.sh` starts a dedicated server with every runtime module, lets it tick, stops it, and fails on a crash, an error in the log or a runtime module that did not load. CI passes it the mod ids from `./gradlew -q :test-server:runtimeModIds`. Mods run the same script through the reusable workflow.

`./gradlew :test-server:showGametestFailures` prints each failed gametest and its reason from the gametest report, so a red run says why in the CI log. It runs `GametestFailures` from `gradle-plugin`, the same code a mod runs through the plugin.

`./gradlew :test-server:runClient` starts a game client with every runtime module and the test server's fixtures loaded, in `test-server/build/client`. It is for checking by eye what a module draws, such as gore's wounds and severed pieces. CI does not run it.

Every runtime module's gametests live in `test-server`, listed under the `fabric-gametest` entrypoint in its `fabric.mod.json`, so no module ships test content to players. Items and data a gametest needs, such as a gun and its data file, live there too, registered under the `gb_test_server` namespace. A mod keeps its own gametests out of its jar with [`src/gametest`](gametest.md#gametests-in-a-mod). A runtime module is any subproject with a `src/main/resources/fabric.mod.json`, so adding one needs no other list to be edited.

CI runs only what a change can affect. `.github/scripts/affected-modules.sh` lists the files a pull request or push changed and works out the affected modules:

- A file inside a module's folder affects that module.
- The Checkstyle rules in `gradle-plugin` affect every module, because every module uses them.
- `docs/`, the root `README.md`, `LICENSE`, the root `.gitignore`, `.claude/`, `.github/CODEOWNERS` and `.github/FUNDING.yml` affect no module.
- Any other file, such as a root Gradle file, the wrapper or a workflow, affects every module.
- A module whose `build.gradle` names another module's project, such as `awareness` naming `config`, is affected when that module is, and so on down the chain.

`.github/scripts/affected-modules-test.sh` checks the script against a small fixture repo, and the `affected` job runs it first.

The jobs that then run:

| Job | Runs when |
| --- | --- |
| `dependencies` | Every run: downloads the dependencies for the other jobs, unless they are already saved |
| `unit-tests (<module>)` | Once per affected module: `./gradlew :<module>:check`, which runs Spotless, Checkstyle and the tests |
| `root-format` | A Gradle or Markdown file changed: `./gradlew :spotlessCheck --configure-on-demand`. It configures only the root project, so Loom never sets up Minecraft for this job |
| `publish-check` | A published module is affected: publishes every module to a local Maven repository and resolves it |
| `watchdog-check` | Any module is affected: tests the watchdog that stops a stalled build |
| `gametests` and `server-smoke` | A runtime module or `test-server` is affected |
| `plugin-comment-check`, `plugin-test-setup-check`, `plugin-mod-ci` and `plugin-mod-release` | `gradle-plugin` or `test-support` is affected: builds `gradle-plugin/test-mod`, a mod that applies only the plugin, through the reusable mod workflows, with the release as a dry run, checks that a comment in its source fails its build, and checks that its stack split test fails when the plugin's test setup is turned off |
| `ci` | Every run that is not cancelled. It passes only when every job that ran passed |

A push to `main` is compared with the commit before it. A release runs every job, because the CI workflow it calls has an `all` input that is on by default. `ci` is the only check required to merge into `main`, beside one approval from a code owner.

Maven Central sometimes turns a CI runner away with `429 Too Many Requests`, because it limits downloads by IP address and other people's jobs share the runners' addresses. The limit lasts longer than a job can usefully wait: two runners that were turned away on 2026-12-23 still were 9 minutes later. About 3 in 100 runners were turned away that day. So CI is set up to need Central as rarely as it can:

- The `dependencies` job downloads every file any other job needs and saves it as one GitHub Actions cache entry. The other jobs wait for it and restore that entry. `mod-ci.yml` has the same job. `mod-release.yml` only restores the entry, so a mod runs `mod-ci.yml` first, as the example release workflow does.
- `.github/scripts/dependency-cache-key.sh` names the entry after the tracked Gradle files, `gradle.properties` files, version catalogs, wrapper settings and the Java code of `gradle-plugin`, which adds dependencies to a mod. While none of those change, the job finds the entry and downloads nothing. A pull request that changes one downloads once and keeps its own entry.
- The entry is shared by every job and commit. An entry per job and commit went over GitHub's 10 GB limit, so GitHub deleted entries that were still needed.
- `.github/scripts/resolve-dependencies.gradle` finds what to download: it resolves every configuration and runs Spotless once, since Spotless fetches its formatter only when it runs. A task that fetches files in another way must be added there.

If the `dependencies` job itself lands on a runner that is turned away, Gradle gives up after 3 tries, a few seconds in all, and prints the address that answered 429. Run the failed jobs again to get another runner. Do not raise Gradle's number of tries: the waits are silent, they repeat for every few files, and they once made jobs hang for over 10 minutes.

`.github/actions/setup-gradle-build` does the setup every Gradle job shares: it checks the wrapper, installs Java, restores the dependencies and adds `.github/scripts/stall-watchdog.gradle` to Gradle. The watchdog stops a build that is still being configured after 5 minutes, or in which no task has finished for 10 minutes, and prints what every thread of Gradle and of the processes it started was waiting for. Configuring normally takes seconds, and the slowest task a few minutes. `GRADLE_CONFIGURATION_LIMIT_SECONDS` and `GRADLE_TASK_LIMIT_SECONDS` change the limits. The gametest steps raise the second to 15 minutes, because a mod's gametests are one long task. The server smoke boot has its own shorter limits and prints the same thread dumps when it passes one. `.github/scripts/stall-watchdog-test.sh` tests the watchdog.

A 429 fails the build even for a file Central does not have, so the builds never ask Central for one. Every repository we declare for files Central does not host uses `exclusiveContent`, so its groups come only from it:

- GeckoLib in `gore` and `animation`.
- Patchouli in `journal`, and `fiber`, a library Patchouli needs that only Fabric's Maven hosts, in the root `build.gradle` for every module.
- Minotaur and CurseForgeGradle from the Gradle Plugin Portal, in `gradle-plugin` and in the release check.
- The shared, Fabric, GeckoLib and Patchouli repositories in the release check.
- The shared and GeckoLib repositories the plugin adds to every mod, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) shows.

Plugins are looked up on the Portal before Central. Give any new dependency from another repository the same `exclusiveContent` setup.

Loom adds its own repositories, and a second, unfiltered copy of Central after them, which the build cannot wrap. So the root build excludes Loom's groups from its own Central: `net.fabricmc`, Loom's `remapped` groups and `net.minecraft`. This works only because the root build declares Central before Loom is applied. Declared any later, Loom's copy of Central would come first and the excludes would do nothing.

### Names Must Survive Remapping

Dev runs, unit tests, gametests and the server smoke boot all use Yarn names. A player's game uses intermediary names, and Loom renames the jar to match when it builds it. Loom renames class references, mixin targets (`method`, `@At(target = ...)`) and descriptors, so Yarn names there are fine. It does not rename a Minecraft name in any other string, such as `@At(value = "CONSTANT", args = "classValue=net/minecraft/...")`. Such a name passes every test and then crashes a real game at startup, as `guns` 0.5.0 to 0.7.0 did.

The rule: outside mixin targets and descriptors, never write a Minecraft class name in a string. Name the class with a class literal, for example through a MixinExtras `@Definition(type = ...)` and `@Expression`, which Loom does rename.

`verifyRemappedNames` enforces it. It reads every class in the remapped jar, nested jars included, and fails on any `net/minecraft/` or `net.minecraft.` name that is not an intermediary name. The 14 classes that the Minecraft 1.21.1 jar ships unobfuscated, such as `net/minecraft/server/MinecraftServer`, keep their names and are allowed. The list is in `UnmappedNames` and must be checked against the game jar on each Minecraft update. Every runtime module's `check` runs it, through a `JavaExec` task in the root build since the root build cannot apply the plugin, and the plugin adds it to every mod's `check`, where it also reads the shared modules the mod nests. A jar built with Loom's older refmap mixin remapping keeps Yarn names in its mixins on purpose and translates them at runtime, so the check cannot tell a real bug from those. It fails such a jar and asks for Loom's static mixin remapping, which Loom 1.17 uses by default.

## Versions

Every version string is `<library version>+<Minecraft version>`, for example `1.4.0+1.21.1`. The library version follows semantic versioning. The part after `+` says which Minecraft line the build is for. Fabric ignores that part when it compares versions. Fabric API versions use the same shape, for example `0.116.12+1.21.1`.

All modules share one version and release together. There is never a `guns` 1.4.0 next to a `gore` 1.3.2.

### Fabric, Loom And GeckoLib

This library and every mod build against the same versions of Fabric, Loom and GeckoLib, so the build plugin sets them in one place. `gradle.properties` holds the Fabric, Loom and GeckoLib versions, and the build reads them from there. The plugin is built with the Minecraft, Yarn, Fabric, GeckoLib and tool versions from the same file, so a mod that applies it does not repeat them. The Gradle version lives in `gradle/wrapper/gradle-wrapper.properties`.

| Tool | Version |
| --- | --- |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.116.19+1.21.1 |
| Fabric Loom | 1.17.21 |
| GeckoLib | 4.9.3 |
| Gradle | 9.9.4 |

The rule:

- A mod never moves to a lower version than the one listed here.
- When a mod needs a newer version, raise it here first. Every mod then moves to it.

Loom will not build against a mod jar made with a newer Loom. So a mod must build with at least the Loom listed here to use a module released from this repo, and this repo can only take a GeckoLib made with the same Loom or an older one.

Two limits keep Loom and GeckoLib where they are:

- Loom 1.18 and later need Java 25 to run Gradle: Loom itself is compiled for Java 25 from 1.18 on, as its [build file](https://github.com/FabricMC/fabric-loom/blob/1.18/build.gradle) shows. Moving past 1.17 means running Gradle on Java 25 here, in CI and in every mod, even though the code itself still targets Java 21.
- GeckoLib 4.9.4 and later were made with Loom 1.19, as the `Fabric-Loom-Version` line in each jar's manifest on [GeckoLib's Maven repository](https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/software/bernie/geckolib/geckolib-fabric-1.21.1/) shows, so GeckoLib stays at 4.9.3 until Loom moves.

No module nests GeckoLib, so a player can still install any newer GeckoLib. Each runtime module's `fabric.mod.json` takes its lowest Fabric Loader, Fabric API, GeckoLib and Patchouli versions from `gradle.properties` when it is built. So raising one of these versions here also raises the lowest version a player needs for every mod that nests a module released after it. Patchouli is the exception: its versions end in `-FABRIC`, and Fabric Loader ranks any such build above a plain number, so the range only tells Minecraft versions apart and accepts every Patchouli build for 1.21.1.

## Compatibility

Two of our mods can be installed together, each nesting its own copy of the same module. Fabric then loads only one copy: the newest version that both mods accept. A copy in a player's `mods` folder beats any nested copy, even an older one. The full rule, with links to Fabric Loader's source and a test on a running server, is in [How Fabric Picks One Nested Copy Of A Module](research/nested-module-loading.md). So a mod must keep working against any newer version of a module within the same major version.

The rules that follow from that:

- A minor or patch release only adds. It never changes or removes anything a mod could use, including saved data and network packets.
- Each mod states the range it accepts in its `fabric.mod.json`, for example `>=1.4.0 <2.0.0`. A mismatch is then a clear error at launch.
- A breaking change means a new major version. Every mod that uses that module is rebuilt against it and released at the same time.
- No mod lists a module's mod id under `provides`, since a provided id takes part in the same choice and could replace the real module.
- When a mod moves onto a module, its old saved data is moved too, never dropped. What Nightborn already saves is listed in [Nightborn Saved Data That Gore And Guns Would Rename](research/nightborn-saved-data.md).

## Releases

Every release is a Git tag. The release workflow builds every module at one version, publishes each to this repo's Maven repository, tags the commit and creates a GitHub release with every module's jar. The Maven repository is the `gh-pages` branch, served by GitHub Pages, so reading it needs no login. A published version is never replaced. How to cut a release and how a mod uses the repository are in [Releasing](releasing.md).

A mod's Gradle build depends on an exact version, never a branch or a commit. The range in `fabric.mod.json` is a separate check, made when the game starts. Updating a mod to a new library version is a change in that mod's repo, like any other dependency update.

## Minecraft Lines

Each Minecraft line has its own branch, for example `mc/1.21.1`, and each branch publishes its own builds. A fix is made once and then copied to the other lines.

Minecraft 26.x ships without obfuscation and has no Yarn mappings, so a 26.x branch uses Mojang's names. See [Minecraft Without Obfuscation, And Yarn](research/unobfuscated-minecraft.md) for what that branch needs.

## Local Work

To try a library change in a mod before it is released, point the mod at a local checkout of this repo with Gradle's `includeBuild`. This is for local work only and is never committed.

## What Is Not Used

Mods never pull the library from a Git link. JitPack and Gradle's Git source dependencies are not used.
