package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.gradle.api.Project;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModExtensionTest {

  @TempDir Path folder;

  @Test
  void theVersionsAreTheSharedOnes() {
    assertEquals(SharedVersions.load(), ModProjects.mod(ModProjects.applied(folder)).getVersions());
  }

  @Test
  void geckolibAddsTheLibraryForThisMinecraftVersion() {
    Project project = ModProjects.applied(folder);
    ModExtension mod = ModProjects.mod(project);

    mod.geckolib();

    SharedVersions versions = mod.getVersions();
    assertEquals(
        List.of(
            "software.bernie.geckolib:geckolib-fabric-"
                + versions.minecraft()
                + ":"
                + versions.geckolib()),
        project.getConfigurations().getByName("modImplementation").getDependencies().stream()
            .filter(dependency -> "software.bernie.geckolib".equals(dependency.getGroup()))
            .map(
                dependency ->
                    dependency.getGroup()
                        + ":"
                        + dependency.getName()
                        + ":"
                        + dependency.getVersion())
            .toList());
    assertTrue(mod.getUsesGeckolib().get());
  }
}
