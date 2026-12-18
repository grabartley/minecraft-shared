package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.modrinth.minotaur.ModrinthExtension;
import com.modrinth.minotaur.dependencies.ModDependency;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.darkhax.curseforgegradle.TaskPublishCurseForge;
import net.darkhax.curseforgegradle.UploadArtifact;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StoreConventionsTest {

  @TempDir Path folder;

  @Test
  void modrinthGetsTheModVersionAndGame() {
    Project project = ModProjects.applied(folder);
    project.setVersion("1.2.3");
    ModrinthExtension modrinth = project.getExtensions().getByType(ModrinthExtension.class);

    assertEquals("sample_mod", modrinth.getProjectId().get());
    assertEquals("1.2.3", modrinth.getVersionNumber().get());
    assertEquals("Sample Mod v1.2.3", modrinth.getVersionName().get());
    assertEquals(StoreConventions.DEFAULT_RELEASE_TYPE, modrinth.getVersionType().get());
    assertEquals(
        List.of(ModProjects.mod(project).getVersions().minecraft()),
        modrinth.getGameVersions().get());
    assertEquals(List.of("fabric"), modrinth.getLoaders().get());
    assertEquals(StoreConventions.NO_CHANGELOG, modrinth.getChangelog().get());
    assertFalse(modrinth.getDebugMode().get());
  }

  @Test
  void modrinthDependenciesFollowTheModBlock() {
    Project project = ModProjects.applied(folder);
    ModExtension mod = ModProjects.mod(project);
    mod.geckolib();
    mod.getRequiredMods().add("trinkets");
    mod.getOptionalMods().add("modmenu");
    ModrinthExtension modrinth = project.getExtensions().getByType(ModrinthExtension.class);

    assertEquals(
        List.of("fabric-api", "geckolib", "trinkets", "modmenu"),
        modrinth.getDependencies().get().stream()
            .map(dependency -> ((ModDependency) dependency).getProjectId())
            .toList());
  }

  @Test
  void curseforgeGetsItsOwnNamesForTheModsDependencies() {
    Project project = ModProjects.applied(folder);
    ModExtension mod = ModProjects.mod(project);
    mod.geckolib();
    mod.getRequiredMods().add("patchouli");
    mod.getOptionalMods().addAll("rei", "modmenu");
    mod.getCurseforgeSlugs().put("modmenu", "mod-menu-custom");

    List<StoreDependencies.Dependency> dependencies =
        StoreConventions.curseforgeDependencies(mod).get();

    assertEquals(
        List.of("fabric-api", "geckolib", "patchouli-fabric"),
        StoreDependencies.ids(dependencies, true));
    assertEquals(
        List.of("roughly-enough-items", "mod-menu-custom"),
        StoreDependencies.ids(dependencies, false));
  }

  @Test
  void theMavenPublicationIsNamedAfterTheArchive() {
    Project project = ModProjects.applied(folder);
    MavenPublication publication =
        (MavenPublication)
            project
                .getExtensions()
                .getByType(PublishingExtension.class)
                .getPublications()
                .getByName("mavenJava");

    assertEquals("sample_mod", publication.getArtifactId());
  }

  @Test
  void theCurseforgeTaskUploadsTheRemappedJar() {
    Project project = ModProjects.applied(folder);
    TaskPublishCurseForge curseforge =
        project.getTasks().named("curseforge", TaskPublishCurseForge.class).get();

    assertEquals("publishing", curseforge.getGroup());
    assertTrue(
        curseforge.getTaskDependencies().getDependencies(curseforge).stream()
            .anyMatch(task -> task.getName().equals("remapJar")));
    assertFalse(curseforge.debugMode);
  }

  @Test
  void theCurseforgeUploadIsDescribedFromTheMod() throws IOException {
    Files.writeString(folder.resolve(StoreConventions.RELEASE_NOTES), "Fixed the vault door.");
    Project project = ModProjects.applied(folder, "curseforge_project_id=123\n");
    project.setVersion("1.2.3");
    ModProjects.mod(project).geckolib();
    TaskPublishCurseForge curseforge =
        project.getTasks().named("curseforge", TaskPublishCurseForge.class).get();

    curseforge.getActions().get(0).execute(curseforge);

    UploadArtifact upload = curseforge.getUploadArtifacts().get(0);
    assertEquals("Sample Mod v1.2.3", upload.displayName);
    assertEquals(StoreConventions.DEFAULT_RELEASE_TYPE, upload.releaseType);
    assertEquals("markdown", upload.changelogType);
    assertEquals("Fixed the vault door.", upload.changelog);
    assertTrue(
        upload.gameVersions.containsAll(
            Set.of(ModProjects.mod(project).getVersions().minecraft(), "Fabric", "Java 21")),
        upload.gameVersions.toString());
  }

  @Test
  void theCurseforgeUploadNeedsAProjectId() {
    Project project = ModProjects.applied(folder);
    TaskPublishCurseForge curseforge =
        project.getTasks().named("curseforge", TaskPublishCurseForge.class).get();

    GradleException error =
        assertThrows(
            GradleException.class, () -> curseforge.getActions().get(0).execute(curseforge));
    assertTrue(error.getMessage().contains("curseforge_project_id"), error.getMessage());
  }

  @Test
  void theStoreProjectsTaskShowsWhatTheUploadsUse() {
    Project project = ModProjects.applied(folder, "curseforge_project_id=123\n");
    ShowStoreProjects show =
        project.getTasks().named("showStoreProjects", ShowStoreProjects.class).get();

    assertEquals(List.of("modrinth=sample_mod", "curseforge=123"), show.lines());
  }

  @Test
  void aNumericCurseforgeProjectIsUsedAsIs() {
    assertEquals(1234567L, StoreConventions.curseforgeProject(" 1234567 "));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "heistcraft", "12a", "-5"})
  void aMissingOrNonNumericCurseforgeProjectIsRefused(String project) {
    GradleException error =
        assertThrows(GradleException.class, () -> StoreConventions.curseforgeProject(project));
    assertTrue(error.getMessage().contains("curseforge_project_id"), error.getMessage());
  }
}
