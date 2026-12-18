package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gradle.StoreDependencies.Dependency;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StoreDependenciesTest {

  @Test
  void everyModRequiresFabricApi() {
    assertEquals(
        List.of(new Dependency("fabric-api", true)),
        StoreDependencies.of(false, List.of(), List.of()));
  }

  @Test
  void aModUsingGeckolibRequiresIt() {
    assertEquals(
        List.of(new Dependency("fabric-api", true), new Dependency("geckolib", true)),
        StoreDependencies.of(true, List.of(), List.of()));
  }

  @Test
  void theModsOwnDependenciesComeAfterTheBaseOnes() {
    assertEquals(
        List.of(
            new Dependency("fabric-api", true),
            new Dependency("geckolib", true),
            new Dependency("trinkets", true),
            new Dependency("modmenu", false),
            new Dependency("emi", false)),
        StoreDependencies.of(true, List.of("trinkets"), List.of("modmenu", "emi")));
  }

  @Test
  void aModNamedTwiceIsListedOnceAndRequiredWins() {
    assertEquals(
        List.of(new Dependency("fabric-api", true), new Dependency("modmenu", false)),
        StoreDependencies.of(false, List.of("fabric-api"), List.of("modmenu", "fabric-api")));
  }

  @Test
  void idsAreSplitByWhetherTheyAreRequired() {
    List<Dependency> dependencies =
        StoreDependencies.of(false, List.of("trinkets"), List.of("modmenu"));

    assertEquals(List.of("fabric-api", "trinkets"), StoreDependencies.ids(dependencies, true));
    assertEquals(List.of("modmenu"), StoreDependencies.ids(dependencies, false));
  }

  @Test
  void curseforgeUsesItsOwnNameForAModWhereTheStoresDiffer() {
    assertEquals(
        List.of(
            new Dependency("fabric-api", true),
            new Dependency("patchouli-fabric", true),
            new Dependency("roughly-enough-items", false)),
        StoreDependencies.onCurseforge(
            StoreDependencies.of(false, List.of("patchouli"), List.of("rei")), Map.of()));
  }

  @Test
  void aModCanNameMoreCurseforgeSlugsAndOverrideTheSharedOnes() {
    assertEquals(
        List.of(new Dependency("my-lib-fabric", true), new Dependency("rei-custom", false)),
        StoreDependencies.onCurseforge(
            List.of(new Dependency("my-lib", true), new Dependency("rei", false)),
            Map.of("my-lib", "my-lib-fabric", "rei", "rei-custom")));
  }
}
