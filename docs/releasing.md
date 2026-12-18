# Releasing

Every release builds all modules at one version, publishes them to this repo's Maven repository, tags the commit and creates a GitHub release. The rules behind this are in [Design](design.md#releases).

## Cutting A Release

1. Open **Actions**, pick **CI/CD** and choose **Run workflow** on `main`, or on the branch of the Minecraft line to release, such as `mc/1.21.1`.
2. Choose the bump: `patch`, `minor` or `major`. A breaking change in any module needs `major`. See [Compatibility](design.md#compatibility).
3. Choose the release type: `alpha`, `beta` or `stable`. Anything but `stable` is marked as a pre-release on GitHub. The Maven repository holds every version the same way.

The workflow then:

1. Runs the same checks as CI: formatting, unit tests, gametests and the dedicated server boot.
2. Takes the newest release for the Minecraft version in `gradle.properties`, bumps it and adds the Minecraft version. The first release for a line starts from `0.0.0`, so a `minor` bump gives `0.1.0+1.21.1`.
3. Builds every module with that version and publishes each to the Maven repository. `test-server` is never published.
4. Tags the commit `v<version>`, for example `v1.4.0+1.21.1`, and creates a GitHub release with generated notes and every module's jar attached.
5. Puts the issues closed since the last release into a milestone named after the tag, and closes it.
6. Waits until GitHub Pages serves the new version, then resolves every module from it in a separate Gradle build with no credentials.

A published version is never replaced. If a run fails after publishing, run its failed jobs again: the same commit carries on from where it stopped. A different commit cannot publish a version that already exists.

## The Maven Repository

The repository is the `gh-pages` branch of this repo, served by GitHub Pages at:

```
https://grabartley.github.io/minecraft-shared
```

Only the release workflow writes to that branch. A rule on the repo stops the branch being deleted or its history rewritten. Reading needs no login, so a mod's CI needs no secret to use it.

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

A runtime module is added with Loom and nested in the mod's jar with `include`:

```groovy
dependencies {
	modImplementation "com.grahambartley.shared:guns:${shared_version}"
	include "com.grahambartley.shared:guns:${shared_version}"
}
```

Then the mod states the range of the module it accepts in its `fabric.mod.json`, using the module's mod id:

```json
"depends": {
	"grahambartley_guns": ">=1.4.0 <2.0.0"
}
```

A build module is added to the build's own classpath, so nothing from it reaches the mod's jar:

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

Updating a mod to a new library version is a change to `shared_version` in that mod's repo, like any other dependency update.
