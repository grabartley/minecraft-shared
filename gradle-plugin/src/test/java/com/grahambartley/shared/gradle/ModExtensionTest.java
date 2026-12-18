package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.gradle.api.Project;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModExtensionTest {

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
