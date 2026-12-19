package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CheckConventionsTest {

  @TempDir Path folder;

  @Test
  void checkRunsEveryCheckButGametests() {
    Project project = ModProjects.applied(folder);
    Task check = project.getTasks().getByName("check");

    Set<String> dependencies =
        check.getTaskDependencies().getDependencies(check).stream()
            .map(Task::getName)
            .collect(Collectors.toSet());
    assertTrue(
        dependencies.containsAll(
            Set.of(
                "spotlessCheck",
                "verifyMainSourceSideSafety",
                "verifyNoBundledMods",
                "verifyRemappedNames",
                "clientTest")),
        dependencies.toString());
    assertFalse(dependencies.contains("runGametest"), dependencies.toString());
  }

  @Test
  void withNoExtrasTheChecksUseTheSharedLists() {
    Project project = ModProjects.applied(folder);

    assertEquals(
        CheckConventions.CLIENT_ONLY_REFERENCES,
        sideSafety(project).getClientOnlyReferences().get());
    assertEquals(CheckConventions.NEVER_BUNDLED_PACKAGES, bundled(project).getPackages().get());
    assertEquals(CheckConventions.NEVER_BUNDLED_MOD_IDS, bundled(project).getModIds().get());
  }

  @Test
  void extrasAreAddedToTheSharedListsWhenEverTheyAreSet() {
    Project project = ModProjects.applied(folder);
    ModExtension mod = ModProjects.mod(project);
    VerifySideSafety sideSafety = sideSafety(project);
    VerifyNoBundledMods bundled = bundled(project);

    mod.getClientOnlyReferences().add("com.example.client.");
    mod.getNeverBundledPackages().addAll("com/example/", "mezz/jei/");
    mod.getNeverBundledModIds().add("example");

    assertEquals(
        List.of("net.minecraft.client.", "com.example.client."),
        sideSafety.getClientOnlyReferences().get());
    assertEquals(
        List.of(
            "com/terraformersmc/modmenu/",
            "mezz/jei/",
            "dev/emi/",
            "me/shedaniel/rei/",
            "software/bernie/geckolib/",
            "com/grahambartley/shared/gametest/",
            "com/example/"),
        bundled.getPackages().get());
    assertEquals(
        List.of(
            "modmenu",
            "jei",
            "emi",
            "roughlyenoughitems",
            "geckolib",
            "grahambartley_gametest",
            "example"),
        bundled.getModIds().get());
  }

  @Test
  void theGametestReportIsReadFromTheBuildFolder() {
    Project project = ModProjects.applied(folder);
    ShowGametestFailures show =
        project.getTasks().named("showGametestFailures", ShowGametestFailures.class).get();

    assertEquals(
        project
            .getLayout()
            .getBuildDirectory()
            .file(LoomConventions.GAMETEST_REPORT)
            .get()
            .getAsFile(),
        show.getReport().get().getAsFile());
  }

  private static VerifySideSafety sideSafety(Project project) {
    return project.getTasks().named("verifyMainSourceSideSafety", VerifySideSafety.class).get();
  }

  private static VerifyNoBundledMods bundled(Project project) {
    return project.getTasks().named("verifyNoBundledMods", VerifyNoBundledMods.class).get();
  }
}
