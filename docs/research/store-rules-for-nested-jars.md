# Store Rules For Nesting Our Own Library Jars

Checked on 2026-12-18.

## Answer

Neither Modrinth nor CurseForge has a written rule about a mod nesting its own library jar. Nothing in either site's rules mentions nested, embedded or bundled jars, or jar-in-jar. Nesting our runtime modules is allowed as things stand.

## Modrinth

- [Content Rules](https://modrinth.com/legal/rules), last changed 13 August 2026, say nothing about nested jars.
- The closest rule is in section 5: every dependency must be listed in the version's Dependencies section. A nested module is part of the mod's own file, not a separate download, so there is nothing to list. Fabric API's 1.21.1 versions, including 0.116.12, list no dependencies at all on Modrinth, though each nests 48 jars of its own.
- Section 4 forbids reuploading other people's work without permission. Our modules are our own code, so it does not apply.
- Modrinth's API has an `embedded` dependency type ([API spec](https://docs.modrinth.com/openapi.yaml), `VersionDependency.dependency_type`). It can only point at a Modrinth project or version. Our modules are not Modrinth projects, so we cannot use it. This is why each mod's store page names the library in words, as the [design](../design.md) says.

## CurseForge

- [Moderation Policies](https://support.curseforge.com/support/solutions/articles/9000197279), last changed 22 October 2026, say nothing about nested jars. The Minecraft section covers modpacks only.
- The closest rule is "Content Copyright": using other authors' content needs a licence or permission. Our own code is not affected.
- The "Project Variants" rule is about uploading variants of one project as separate projects. We never upload modules as projects, so it does not apply.
- The [Website Rules](https://support.curseforge.com/support/solutions/articles/9000197998--curseforge-website-rules) cover comments and forums only.

## Fabric API As Precedent

Fabric API is hosted on both sites and nests its own modules the same way we plan to.

- [fabric-api 0.116.12+1.21.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.12+1.21.1/fabric-api-0.116.12+1.21.1.jar), the version this repo used when this was checked, has 48 entries in its `fabric.mod.json` `jars` list and 48 jars in `META-INF/jars`.
- The newest 1.21.1 build, 0.116.19+1.21.1, nests 49. The extra one is `fabric-tag-api-v1`.

## Not Checked

- CurseForge's moderation guides article ([9000259760](https://support.curseforge.com/en/support/solutions/articles/9000259760)) did not load, so only the full Moderation Policies article was read.
- Fabric API's CurseForge listing was not opened. Its presence there is well known but was not re-checked today.

## What To Watch

Both sites change their rules without notice. Before each mod release, check the two rule pages above for anything new about embedded or nested files.
