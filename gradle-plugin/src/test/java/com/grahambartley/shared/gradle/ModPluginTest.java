package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gradle.api.Project;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModPluginTest {

  @TempDir Path folder;

  @Test
  void theModIsReadFromFabricModJson() {
    ModExtension mod = ModProjects.mod(ModProjects.applied(folder));

    assertEquals("sample_mod", mod.getId());
    assertEquals("Sample Mod", mod.getName());
  }

  @Test
  void theStoreProjectsDefaultToTheModId() {
    ModExtension mod = ModProjects.mod(ModProjects.applied(folder));

    assertEquals("sample_mod", mod.getModrinthProject().get());
    assertFalse(mod.getCurseforgeProject().isPresent());
  }

  @Test
  void gradlePropertiesNameTheStoreProjects() {
    ModExtension mod =
        ModProjects.mod(
            ModProjects.applied(
                folder, "modrinth_project=sample\ncurseforge_project_id=1234567\n"));

    assertEquals("sample", mod.getModrinthProject().get());
    assertEquals("1234567", mod.getCurseforgeProject().get());
  }

  @Test
  void theModListsStartEmpty() {
    ModExtension mod = ModProjects.mod(ModProjects.applied(folder));

    assertFalse(mod.getUsesGeckolib().get());
    assertEquals(List.of(), mod.getRequiredMods().get());
    assertEquals(List.of(), mod.getOptionalMods().get());
    assertEquals(Map.of(), mod.getCurseforgeSlugs().get());
    assertEquals(List.of(), mod.getClientOnlyReferences().get());
    assertEquals(List.of(), mod.getNeverBundledPackages().get());
    assertEquals(List.of(), mod.getNeverBundledModIds().get());
  }

  @Test
  void everyConventionIsApplied() {
    Project project = ModProjects.applied(folder);

    for (String plugin :
        List.of(
            "java",
            "fabric-loom",
            "checkstyle",
            "jacoco",
            "com.diffplug.spotless",
            "maven-publish",
            "com.modrinth.minotaur")) {
      assertTrue(project.getPluginManager().hasPlugin(plugin), plugin + " is not applied");
    }
  }
}
