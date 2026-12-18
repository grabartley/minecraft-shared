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

Add the repository to the mod's `build.gradle`:

```groovy
repositories {
	maven {
		name = 'Minecraft Shared'
		url = 'https://grabartley.github.io/minecraft-shared'
		content {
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

`gore` draws with GeckoLib. Its published POM names GeckoLib, but its jar does not nest it. A mod that uses `gore` adds GeckoLib's Maven repository, `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/`, and depends on GeckoLib itself, as Nightborn and HeistCraft already do.

Then the mod states the range of the module it accepts in its `fabric.mod.json`, using the module's mod id:

```json
"depends": {
	"grahambartley_guns": ">=1.4.0 <2.0.0"
}
```

A build module is added to the build's own classpath, so nothing from it reaches the mod's jar. `gradle-plugin` has no plugin to apply yet, so this only puts it on the classpath until it does:

```groovy
buildscript {
	repositories {
		maven { url = 'https://grabartley.github.io/minecraft-shared' }
	}
	dependencies {
		classpath "com.grahambartley.shared:gradle-plugin:1.4.0+1.21.1"
	}
}
```

`common` is published too, but how it reaches a mod is not decided yet. See [Plain Java Code](design.md#plain-java-code).

Updating a mod to a new library version is a change to `shared_version` in that mod's repo, like any other dependency update.
