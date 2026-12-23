package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loom.api.LoomGradleExtensionAPI;
import org.gradle.api.Project;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.jvm.tasks.Jar;
import org.gradle.language.jvm.tasks.ProcessResources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GametestConventionsTest {

  @TempDir Path folder;

  @Test
  void aModWithNoGametestsGetsNoSourceSet() {
    assertNull(sourceSets(ModProjects.applied(folder)).findByName("gametest"));
  }

  @Test
  void onlyTheGametestRunsLoadTheGametests() throws IOException {
    Project project = withGametests("sample_mod_gametest");
    LoomGradleExtensionAPI loom = project.getExtensions().getByType(LoomGradleExtensionAPI.class);

    assertEquals("gametest", loom.getRuns().getByName("gametest").getSource(project).getName());
    assertEquals(
        "gametest", loom.getRuns().getByName("gametestServer").getSource(project).getName());
    assertEquals("main", loom.getRuns().getByName("serverSmoke").getSource(project).getName());
    assertNotNull(loom.getMods().findByName("sample_mod_gametest"));
  }

  @Test
  void gametestsSeeTheModAndUnitTestsSeeTheGametests() throws IOException {
    Project project = withGametests("sample_mod_gametest");
    project.getConfigurations().forEach(configuration -> configuration.getDependencies().clear());
    SourceSetContainer sourceSets = sourceSets(project);
    SourceSet main = sourceSets.getByName("main");
    SourceSet gametest = sourceSets.getByName("gametest");
    SourceSet test = sourceSets.getByName("test");

    assertTrue(seesClassesOf(gametest, main));
    assertTrue(seesClassesOf(test, gametest));
    assertFalse(seesClassesOf(main, gametest));
  }

  @Test
  void theModJarHoldsNoGametests() throws IOException {
    Project project = withGametests("sample_mod_gametest");
    Path compiled = folder.resolve("build/classes/java/gametest/a/BowGameTest.class");
    Files.createDirectories(compiled.getParent());
    Files.writeString(compiled, "class");

    Jar jar = project.getTasks().named("jar", Jar.class).get();

    assertTrue(
        jar.getSource().getFiles().stream()
            .noneMatch(f -> f.getName().equals("BowGameTest.class")));
  }

  @Test
  void theGametestModJsonGetsTheVersions() throws IOException {
    Project project = withGametests("sample_mod_gametest");
    project.setVersion("1.2.3");

    assertEquals(
        "1.2.3",
        project
            .getTasks()
            .named("processGametestResources", ProcessResources.class)
            .get()
            .getInputs()
            .getProperties()
            .get("version"));
  }

  @Test
  void aModThatShipsItsGametestsIsRefused() {
    Project project =
        ModProjects.unapplied(
            folder,
            "",
            "{\"id\": \"sample_mod\", \"entrypoints\": {\"fabric-gametest\": [\"a.B\"]}}");

    assertTrue(refusal(project).contains("src/gametest"));
  }

  @Test
  void gametestsWithTheIdOfTheModAreRefused() throws IOException {
    Project project = unappliedWithGametests("sample_mod");

    assertTrue(refusal(project).contains("sample_mod_gametest"));
  }

  private Project withGametests(String id) throws IOException {
    Project project = unappliedWithGametests(id);
    project.getPluginManager().apply(ModPlugin.class);
    return project;
  }

  private Project unappliedWithGametests(String id) throws IOException {
    Path modJson = folder.resolve(GametestConventions.MOD_JSON);
    Files.createDirectories(modJson.getParent());
    Files.writeString(modJson, "{\"id\": \"" + id + "\"}");
    return ModProjects.unapplied(folder, "");
  }

  private static String refusal(Project project) {
    Throwable error =
        assertThrows(
            RuntimeException.class, () -> project.getPluginManager().apply(ModPlugin.class));
    while (error.getCause() != null) {
      error = error.getCause();
    }
    return error.getMessage();
  }

  private static boolean seesClassesOf(SourceSet source, SourceSet other) {
    File classes = other.getJava().getClassesDirectory().get().getAsFile();
    return source.getCompileClasspath().contains(classes);
  }

  private static SourceSetContainer sourceSets(Project project) {
    return project.getExtensions().getByType(SourceSetContainer.class);
  }
}
