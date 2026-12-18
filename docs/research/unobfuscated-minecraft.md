# Minecraft Without Obfuscation, And Yarn

Checked on 2026-12-18.

## Answer

Yes. Minecraft's 26.x line ships without obfuscation, starting with 26.1. Fabric stopped making Yarn and Intermediary after 1.21.11, so no Yarn exists for 26.x. Nothing changes for this repo while it stays on 1.21.1.

## Sources

- Mojang, [Removing obfuscation in Java Edition](https://www.minecraft.net/en-us/article/removing-obfuscation-in-java-edition), 29 October 2025. Obfuscation ends with the first snapshot after the Mounts of Mayhem drop (1.21.11).
- Fabric, [Removing Obfuscation from Fabric](https://fabricmc.net/2025/10/31/obfuscation.html), 31 October 2025. Intermediary goes away. Yarn for existing versions stays open to contributions.
- Fabric, [Fabric for Minecraft 1.21.11](https://fabricmc.net/2025/12/05/12111.html), 5 December 2025. Yarn and Intermediary stop after 1.21.11. Modders should move to Mojang's names.
- Minecraft Wiki, [26.1 Snapshot 1](https://minecraft.wiki/w/Java_Edition_26.1-snapshot-1), 16 December 2025, the first build with no obfuscation. [26.1](https://minecraft.wiki/w/Java_Edition_26.1) was released on 24 March 2026.
- Fabric, [Fabric for Minecraft 26.1](https://fabricmc.net/2026/03/14/261.html), 14 March 2026. 26.1 is the first version without obfuscation. Yarn is no longer supported. Fabric API's names were changed to Mojang's.
- Fabric's [Yarn Maven metadata](https://maven.fabricmc.net/net/fabricmc/yarn/maven-metadata.xml). The last build is `1.21.11+build.6`. There are no 26.x builds. `1.21.1+build.3`, which this repo uses, is still published.
- Fabric docs, [Migrating Mappings](https://docs.fabricmc.net/1.21.11/develop/porting/mappings/) and [Porting to 26.1](https://docs.fabricmc.net/26.1.2/develop/porting/).

## What It Means For This Repo

### On 1.21.1

Nothing changes. 1.21.1 is still obfuscated, its Yarn build is still published, and Loom keeps supporting old versions. The repo and its mods can stay on Yarn for as long as they stay on 1.21.1.

### Opening a 26.x branch

The design gives each Minecraft line its own branch. A 26.x branch cannot use Yarn, so its first change must be to move to Mojang's names, before the Minecraft version is bumped:

1. Bump Loom on the 1.21.1 code first. Fabric's migration docs assume Loom 1.13 or newer, and this repo is on 1.11.
2. Run `./gradlew migrateMappings --mappings "net.minecraft:mappings:1.21.1"`, plus `migrateClientMappings` for the client source set and `migrateClassTweakerMappings` for access wideners.
3. Replace the Yarn `mappings` line with `mappings loom.officialMojangMappings()`, then check every mixin by hand.
4. Then move to 26.x. The plugin id becomes `net.fabricmc.fabric-loom`, which does not remap anything. The `mappings` line goes away. `modImplementation`, `modCompileOnly` and `modApi` become `implementation`, `compileOnly` and `api`. `remapJar` becomes `jar`. Access widener headers change `named` to `official`. The Fabric 26.1 post asks for Loom 1.15, Gradle 9.4 and Java 25; check the current versions when the branch is made.

### Shared code between lines

- Every runtime module has to be rebuilt for 26.x. A 1.21.1 module jar cannot be nested in a 26.x mod.
- Code on the 1.21.1 branch uses Yarn names and code on a 26.x branch uses Mojang names. Fixes copied between the two will need their Minecraft names translated. The plain Java `common` module uses no Minecraft classes, so it is not affected.
- Our mods must move to Mojang's names on their own 26.x branches too, so that both sides of a fix use the same names.

## Not Checked

- Whether Loom 1.11 can already run `migrateMappings` with Mojang's names. Fabric's docs assume 1.13 or newer, so plan on the bump.
- The Fabric 26.1 post is dated ten days before the Wiki's release date for 26.1. The gap was not looked into, since it does not change the answer.
