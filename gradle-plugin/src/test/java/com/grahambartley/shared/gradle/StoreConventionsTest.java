package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.modrinth.minotaur.dependencies.Dependency;
import com.modrinth.minotaur.dependencies.ModDependency;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.gradle.api.GradleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StoreConventionsTest {

  @Test
  void requiredModsComeFirstThenOptionalOnes() throws ReflectiveOperationException {
    List<Dependency> dependencies =
        StoreConventions.modrinthDependencies(
            List.of("fabric-api", "geckolib"), List.of("modmenu"));

    assertEquals(
        List.of("fabric-api:REQUIRED", "geckolib:REQUIRED", "modmenu:OPTIONAL"),
        describe(dependencies));
  }

  @Test
  void noModsMeansNoDependencies() {
    assertEquals(List.of(), StoreConventions.modrinthDependencies(List.of(), List.of()));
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

  private static List<String> describe(List<Dependency> dependencies)
      throws ReflectiveOperationException {
    Method type = Dependency.class.getDeclaredMethod("getDependencyType");
    type.setAccessible(true);
    List<String> described = new ArrayList<>();
    for (Dependency dependency : dependencies) {
      described.add(((ModDependency) dependency).getProjectId() + ":" + type.invoke(dependency));
    }
    return described;
  }
}
