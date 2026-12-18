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
