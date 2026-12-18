package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.loom.api.LoomGradleExtensionAPI;
import net.fabricmc.loom.configuration.ide.RunConfigSettings;
import org.gradle.api.Project;
import org.gradle.api.tasks.SourceSetContainer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoomConventionsTest {

  @TempDir Path folder;

  @Test
  void theClientRunsAsADevPlayer() {
    RunConfigSettings client = loom(ModProjects.applied(folder)).getRuns().getByName("client");

    assertEquals(List.of("--username", "DevPlayer"), client.getProgramArguments().get());
  }

  @Test
  void gametestsRunOnAServerAndWriteAReport() {
    Project project = ModProjects.applied(folder);
    RunConfigSettings gametest = loom(project).getRuns().getByName("gametest");

    assertEquals("net.fabricmc.loader.launch.knot.KnotServer", gametest.getMainClass().get());
    assertEquals(
        project.file(LoomConventions.GAMETEST_DIR), gametest.getRunDirectory().get().getAsFile());
    assertEquals("true", gametest.getSystemProperties().get().get("fabric-api.gametest"));
    assertEquals(
        project
            .getLayout()
            .getBuildDirectory()
            .file(LoomConventions.GAMETEST_REPORT)
            .get()
            .getAsFile()
            .getPath(),
        gametest.getSystemProperties().get().get("fabric-api.gametest.report-file"));
    assertTrue(gametest.getProgramArguments().get().contains("--nogui"));
  }

  @Test
  void theSmokeBootRunsAPlainServer() {
    Project project = ModProjects.applied(folder);
    RunConfigSettings smoke = loom(project).getRuns().getByName("serverSmoke");

    assertEquals("net.fabricmc.loader.launch.knot.KnotServer", smoke.getMainClass().get());
    assertEquals(
        project.file(LoomConventions.SERVER_SMOKE_DIR), smoke.getRunDirectory().get().getAsFile());
    assertFalse(smoke.getSystemProperties().get().containsKey("fabric-api.gametest"));
  }

  @Test
  void theGametestServerRunSharesTheGametestSettings() {
    RunConfigSettings server =
        loom(ModProjects.applied(folder)).getRuns().getByName("gametestServer");

    assertEquals("true", server.getSystemProperties().get().get("fabric-api.gametest"));
  }

  @Test
  void anAccessWidenerIsUsedOnlyWhenTheModHasOne() throws IOException {
    assertFalse(
        loom(ModProjects.applied(folder.resolve("without"))).getAccessWidenerPath().isPresent());

    Path with = folder.resolve("with");
    Path widener = with.resolve("src/main/resources/sample_mod.accesswidener");
    Files.createDirectories(widener.getParent());
    Files.writeString(widener, "accessWidener v2 named\n");
    Project project = ModProjects.applied(with);

    assertEquals(
        widener.toRealPath(),
        loom(project).getAccessWidenerPath().get().getAsFile().toPath().toRealPath());
  }

  @Test
  void dataGenerationIsSetUpOnlyForAModWithADataGenerator() {
    assertNull(
        loom(ModProjects.applied(folder.resolve("without"))).getRuns().findByName("datagen"));

    Project project =
        ModProjects.unapplied(
            folder.resolve("with"),
            "",
            "{\"id\": \"sample_mod\", \"entrypoints\": {\"fabric-datagen\": [\"a.B\"]}}");
    project.getPluginManager().apply(ModPlugin.class);

    assertNotNull(loom(project).getRuns().findByName("datagen"));
  }

  @Test
  void clientTestsHaveTheirOwnSourceSetAndTask() {
    Project project = ModProjects.applied(folder);

    assertTrue(
        project
            .getExtensions()
            .getByType(SourceSetContainer.class)
            .getNames()
            .contains("clientTest"));
    assertEquals("verification", project.getTasks().getByName("clientTest").getGroup());
  }

  @Test
  void minecraftFabricAndTestLibrariesAreAdded() {
    Project project = ModProjects.applied(folder);
    SharedVersions versions = SharedVersions.load();

    assertEquals(
        Set.of("com.mojang:minecraft:" + versions.minecraft()), coordinates(project, "minecraft"));
    assertTrue(
        coordinates(project, "modImplementation")
            .containsAll(
                Set.of(
                    "net.fabricmc:fabric-loader:" + versions.loader(),
                    "net.fabricmc.fabric-api:fabric-api:" + versions.fabricApi())));
    for (String sourceSet : List.of("test", "clientTest")) {
      assertTrue(
          coordinates(project, sourceSet + "Implementation")
              .containsAll(
                  Set.of(
                      "org.junit.jupiter:junit-jupiter:" + versions.junit(),
                      "org.mockito:mockito-core:" + versions.mockito())),
          sourceSet);
    }
    assertTrue(
        coordinates(project, "testImplementation")
            .contains("net.fabricmc:fabric-loader-junit:" + versions.loader()));
  }

  private static Set<String> coordinates(Project project, String configuration) {
    return project.getConfigurations().getByName(configuration).getDependencies().stream()
        .map(d -> d.getGroup() + ":" + d.getName() + ":" + d.getVersion())
        .collect(Collectors.toSet());
  }

  private static LoomGradleExtensionAPI loom(Project project) {
    return project.getExtensions().getByType(LoomGradleExtensionAPI.class);
  }
}
