# Releasing

Every release builds all modules at one version, publishes them to this repo's Maven repository, tags the commit and creates a GitHub release. The rules behind this are in [Design](design.md#releases).

## Cutting A Release

1. Open **Actions**, pick **CI/CD** and choose **Run workflow** on `main`, or on the branch of the Minecraft line to release, such as `mc/1.21.1`.
2. Choose the bump: `patch`, `minor` or `major`. A breaking change in any module needs `major`. The bump defaults to `patch`, so pick `minor` for the first release of a line to get `0.1.0`. See [Compatibility](design.md#compatibility).
3. Choose the release type: `alpha`, `beta` or `stable`. Anything but `stable` is marked as a pre-release on GitHub. The Maven repository holds every version the same way.

The workflow then:

1. Runs the same checks as CI: formatting, unit tests, gametests and the dedicated server boot.
2. Takes the newest version for the Minecraft version in `gradle.properties`, from both the GitHub releases and the Maven repository, bumps it and adds the Minecraft version. The first release for a line starts from `0.0.0`, so a `minor` bump gives `0.1.0+1.21.1`. The workflow always sets the version itself: `library_version` in `gradle.properties` is only the version of local builds.
3. Builds every module with that version and publishes each to the Maven repository. `test-server` is never published.
4. Tags the commit `v<version>`, for example `v1.4.0+1.21.1`, and creates a GitHub release with generated notes and every module's jar attached. The first release of a second Minecraft line says so in place of generated notes, since GitHub would compare it with another line's release.
5. Puts the issues closed since the last release into a milestone named after the tag, and closes it.
6. Waits until GitHub Pages serves the new version, then resolves every module from it in a separate Gradle build with no credentials.

A published version is never replaced. Each published POM records the commit it was built from, which decides what a later run does:

- If a run fails after publishing, choose **Re-run failed jobs** on that run. It keeps the same commit, so it skips publishing and creates or completes the tag and release. This covers a failure while making the changelog, the tag or the release, or while uploading jars. A fresh **Run workflow** takes the newest commit on the branch instead, which may have moved on. Once a later version is published, a rerun of the older run stops with an error instead.
- If only the `verify` job fails, for example because Pages was slow, the release is already complete. Choose **Re-run failed jobs** so only the check runs again.
- A run on a commit that already has a release tag for this Minecraft version stops with an error, so the same code is never released twice. So does a run on a commit older than the newest published version.
- A run on a new commit releases the next version. If an earlier run published a version but never made its release, that version stays in the Maven repository with no tag. No mod should use it.

## The Maven Repository

The repository is the `gh-pages` branch of this repo, served by GitHub Pages at:

```
https://grabartley.github.io/minecraft-shared
```

Only the release workflow should write to that branch. Nothing but a rule on the repo enforces this: the branch cannot be deleted or force pushed, but anyone who can push to the repo can still add commits to it. Reading needs no login, so a mod's CI needs no secret to use it.

Every module is published under the group `com.grahambartley.shared` with its module name as the artifact, for example `com.grahambartley.shared:guns:1.4.0+1.21.1`.

## Using A Module In A Mod

Add the repository to the mod's `build.gradle` as the only source of the `com.grahambartley.shared` group, so Gradle never asks Maven Central for it and a Central rate limit cannot fail the build. Skip this when the mod applies [the plugin](#building-a-mod-with-the-plugin), which adds it:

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
}
```

Put the exact version in the mod's `gradle.properties`:

```properties
shared_version=1.4.0+1.21.1
```

A runtime module is added with Loom and nested in the mod's jar with `include`. The mod must build with the Loom version in [Fabric, Loom And GeckoLib](design.md#fabric-loom-and-geckolib) or a newer one:

```groovy
dependencies {
	modImplementation "com.grahambartley.shared:guns:${shared_version}"
	include "com.grahambartley.shared:guns:${shared_version}"
}
```

`gametest` is a test module. A mod adds it to its gametests only and never nests it, as [Gametest](gametest.md#adding-it-to-a-mod) shows.

`gore` draws with GeckoLib and `animation` reads clips with it. Their published POMs name GeckoLib, but their jars do not nest it. A mod that uses `gore`, `animation`, or `guns` or `skills`, which build on `animation`, adds GeckoLib's Maven repository, `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/`, and depends on GeckoLib itself, as Nightborn and HeistCraft already do. With the plugin, `mod { geckolib() }` does both.

`journal` shows books with Patchouli in the same way. A mod that uses it adds Patchouli's Maven repository, takes Patchouli's `fiber` library from Fabric's Maven, and depends on Patchouli at the version in this repo's `gradle.properties` or a newer one. With the plugin, it also lists Patchouli as a required mod for its store pages:

```groovy
mod {
	requiredMods.add 'patchouli'
}

repositories {
	exclusiveContent {
		forRepository {
			maven {
				name = 'BlameJared'
				url = 'https://maven.blamejared.com/'
			}
		}
		filter {
			includeGroup 'vazkii.patchouli'
		}
	}
	exclusiveContent {
		forRepository {
			maven {
				name = 'FabricLibraries'
				url = 'https://maven.fabricmc.net/'
			}
		}
		filter {
			includeGroup 'me.zeroeightsix'
		}
	}
}

dependencies {
	modImplementation "vazkii.patchouli:Patchouli:${patchouli_version}-FABRIC"
}
```

The mod also puts `"patchouli": ">=1.21.1-92"` under `depends` in its `fabric.mod.json`. This accepts any Patchouli build for 1.21.1, as [the design](design.md) explains.

`awareness` and `gore` build on `config`. Their jars do not nest `config`, so a mod that uses either adds and nests `config` too, at the same version.

`guns` builds on `controls`, `config`, `animation` and `datafiles` in the same way, so a mod that uses `guns` adds and nests all four too, at the same version.

Then the mod states the range of the module it accepts in its `fabric.mod.json`, using the module's mod id:

```json
"depends": {
	"gb_guns": ">=1.4.0 <2.0.0"
}
```

A build module runs in the mod's build, so nothing from it reaches the mod's jar. `gradle-plugin` is applied as a plugin, as [Building A Mod With The Plugin](#building-a-mod-with-the-plugin) shows. `structures-tool` is a plain dependency of the mod's own structure generator project, such as `tools/structures`, never of the mod itself, as [Structures Tool](structures-tool.md#adding-it-to-a-mod) shows. The plugin adds `test-support` to the mod's unit tests by itself.

`common` is published too, but how it reaches a mod is not decided yet. See [Plain Java Code](design.md#plain-java-code).

Updating a mod to a new library version is a change to `shared_version` in that mod's repo, like any other dependency update. A mod that applies the plugin also moves the plugin version in `settings.gradle` and the workflow tags to the same release.

## Building A Mod With The Plugin

`gradle-plugin` holds the Gradle plugin `com.grahambartley.shared.mod`. A mod that applies it gets the build every mod shares, so its own `build.gradle` keeps only what is its own. The plugin needs the Gradle version in [Fabric, Loom And GeckoLib](design.md#fabric-loom-and-geckolib) or a newer one.

The mod's `settings.gradle` adds the repositories and the plugin version:

```groovy
pluginManagement {
	repositories {
		maven {
			name = 'Minecraft Shared'
			url = 'https://grabartley.github.io/minecraft-shared'
		}
		maven {
			name = 'Fabric'
			url = 'https://maven.fabricmc.net/'
		}
		gradlePluginPortal()
		mavenCentral()
	}
	plugins {
		id 'com.grahambartley.shared.mod' version '1.4.0+1.21.1'
	}
}
```

Its `build.gradle` applies the plugin and adds its own dependencies:

```groovy
plugins {
	id 'com.grahambartley.shared.mod'
}

mod {
	geckolib()
	optionalMods.add 'modmenu'
}

dependencies {
	modImplementation "com.grahambartley.shared:guns:${shared_version}"
	include "com.grahambartley.shared:guns:${shared_version}"
}
```

The plugin reads the mod id and name from `src/main/resources/fabric.mod.json`, and sets:

- Java 21, sources jar, the `LICENSE` file in the jar, and the Maven repositories of this library and GeckoLib.
- Loom with split client and server source sets, the mod's access widener if `src/main/resources/<mod id>.accesswidener` exists, and the `client`, `gametest`, `gametestServer` and `serverSmoke` runs. `runGametest` writes `build/gametest-results.xml` and stops after 15 minutes.
- Minecraft, Yarn, Fabric Loader and Fabric API at the versions this library builds with, so the mod does not repeat them. `mod { geckolib() }` adds GeckoLib the same way. `fabric.mod.json` can use `${version}`, `${minecraftVersion}`, `${loaderVersion}`, `${fabricVersion}` and `${geckolibVersion}`.
- A `gametest` source set when the mod has a `src/gametest` folder, as [Gametests In A Mod](gametest.md#gametests-in-a-mod) shows. The build fails if `src/main/resources/fabric.mod.json` lists gametests, because players would download them.
- JUnit, Mockito and Fabric Loader JUnit for `test`, and a `clientTest` source set and task for tests of client code.
- `test-support` at the plugin's own version for `test` and `clientTest`, with JUnit extension autodetection turned on for every test task. Its extension runs each test with the test class's loader, which is the game class loader under Fabric Loader JUnit, as the thread context loader. Without it, Gradle runs the tests on a thread whose context loader is still the app class loader, and code that looks up services through the context loader fails. GeckoLib does this when an `ItemStack` is split, so a mod with GeckoLib could not split a stack in a unit test. A mod needs no extension, services file or `junit-platform.properties` of its own for this.
- Spotless, Checkstyle with the no-comments rule, and JaCoCo. The coverage report counts `test` and `clientTest` together, over the `main` and `client` code. Running `test` alone does not run `clientTest`, and its report reuses the last `clientTest` results if there are any, so use `check` for a full report. Coverage watches only `com.grahambartley` classes, and leaves out the gametests. Watching Minecraft and other libraries slows the unit tests down, and the report never shows them.
- `check` runs Spotless, Checkstyle, the unit tests, `clientTest`, `verifyMainSourceSideSafety`, which fails if `main` names a client class, `verifyNoBundledMods`, which fails if the jar nests Mod Menu, JEI, EMI, REI, GeckoLib or the `gametest` module, and `verifyRemappedNames`, which fails if the remapped jar or a jar it nests still names a Minecraft class in a string. It does not run the gametests.
- `showGametestFailures` prints each failed gametest as a GitHub annotation.
- `showStoreProjects` prints the Modrinth and CurseForge projects the uploads use.
- `modrinth` and `curseforge` upload the remapped jar, with `fabric-api`, GeckoLib when the mod uses `geckolib()`, and any `requiredMods` as required and `optionalMods` as optional. They read `MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`, `MOD_RELEASE_TYPE` and `release-notes.md`. `MOD_PUBLISH_DRY_RUN=true` checks an upload without sending it.

The mod's `gradle.properties` holds `mod_version` and `maven_group`, and can set `archives_base_name` when the jar is not named after the mod id, `modrinth_project` when the Modrinth project is not named after the mod id, and `curseforge_project_id`. `shared_maven` points the library's modules at another Maven repository, such as a local folder of modules not released yet, given as a URL or a path relative to the mod.

The `mod` block adds to what the plugin already sets, so a mod lists only its own extras:

| Setting | The plugin already has | A mod adds |
| --- | --- | --- |
| `geckolib()` | | GeckoLib as a dependency and a required store dependency. |
| `requiredMods` | `fabric-api` | Other mods players must install. |
| `optionalMods` | | Mods that work with this one but are not needed. |
| `curseforgeSlugs` | `patchouli` is `patchouli-fabric` and `rei` is `roughly-enough-items` | CurseForge names for mods whose Modrinth id differs, as `curseforgeSlugs.put 'modrinth-id', 'curseforge-slug'`. |
| `clientOnlyReferences` | `net.minecraft.client.` | Its own client packages that `main` must not name. |
| `neverBundledPackages` | Mod Menu, JEI, EMI, REI and GeckoLib packages | Other packages the jar must not nest. |
| `neverBundledModIds` | `modmenu`, `jei`, `emi`, `roughlyenoughitems`, `geckolib`, `gb_gametest` | Other mod ids the jar must not nest. |

When `fabric.mod.json` has a `fabric-datagen` entrypoint, the plugin sets up data generation on the server side, writing to `src/main/generated`. Commit that folder and ignore `src/main/generated/.cache/`, which changes on every run. Anything else stays in the mod's own `build.gradle`. For example, a mod that formats Java outside `src` sets `spotless.java.target` itself, and a mod whose gametests need more memory adds `loom.runs.gametest.jvmArguments.add '-Xmx3g'`.

## Mod Workflows

A mod's CI and release run the reusable workflows in this repo, so every mod checks and releases the same way. Pin them to the release tag of the plugin the mod uses.

[examples/mod-ci.yml](examples/mod-ci.yml) is a mod's `.github/workflows/ci.yml`. It runs on pushes and pull requests to `main`, and a new push to a pull request cancels the run before it.

`mod-ci.yml` runs `check`, the gametests, the dedicated server smoke boot and a snapshot jar, and ends in a `ci` job that passes only when every job that ran passed. Make that job the only required check on `main`. GitHub names it after the mod's calling job too, so with the example above it is `checks / ci`. Its inputs:

| Input | Default | What it does |
| --- | --- | --- |
| `mod-id` | | The mod id in `fabric.mod.json`. The smoke boot checks this mod loaded. |
| `project-dir` | `.` | The folder that holds the mod's `settings.gradle`. |
| `prepare` | | A shell command run before each Gradle build, for example to publish something the build needs. |
| `datagen` | `false` | Runs `runDatagen` and fails if `src/main/generated` changes. |
| `gametests` | `true` | Runs `runGametest`. |
| `server-smoke` | `true` | Boots a dedicated server with the mod. |

[examples/mod-cicd.yml](examples/mod-cicd.yml) is a mod's `.github/workflows/cicd.yml`. It runs `mod-ci.yml` first and releases only when that passes. The calling job must grant `contents` and `issues` write and `pull-requests` read, as the example does, because the release tags the commit, creates the GitHub release, reads the merged pull requests and fills the milestone.

`mod-release.yml` checks the store settings, takes the next `v<major>.<minor>.<patch>` from the GitHub releases, builds the jar, tags the commit, creates the GitHub release, uploads to Modrinth and CurseForge, and puts the closed issues into a milestone. It needs the `MODRINTH_TOKEN` secret, and `CURSEFORGE_TOKEN` when `curseforge` is on. It reads both store projects from the plugin with `showStoreProjects`, so they come only from `gradle.properties`. Its inputs:

| Input | Default | What it does |
| --- | --- | --- |
| `bump` | | `patch`, `minor` or `major`. |
| `release-type` | | `alpha`, `beta` or `stable`. |
| `curseforge` | `true` | Set `false` for a mod that is not on CurseForge. |
| `project-dir` | `.` | As in `mod-ci.yml`. |
| `prepare` | | As in `mod-ci.yml`. |
| `dry-run` | `false` | Builds and checks the Modrinth upload, but tags, releases and uploads nothing. CurseForge is skipped, because its dry run still needs a real token. |

Both workflows also take an optional `GRADLE_ENCRYPTION_KEY` secret, which encrypts the Gradle cache that GitHub Actions saves between runs.

The CI of this repo runs both workflows on `gradle-plugin/test-mod`, a small mod that applies only the plugin, whenever the plugin or a workflow changes. To build it by hand, publish the plugin first:

```bash
.github/scripts/publish-for-check.sh gradle-plugin
./gradlew -p gradle-plugin/test-mod build
```
