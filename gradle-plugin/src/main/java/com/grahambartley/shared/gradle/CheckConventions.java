package com.grahambartley.shared.gradle;

import java.util.List;
import java.util.stream.Stream;
import org.gradle.api.Project;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

final class CheckConventions {

  static final List<String> CLIENT_ONLY_REFERENCES = List.of("net.minecraft.client.");
  static final List<String> NEVER_BUNDLED_PACKAGES =
      List.of(
          "com/terraformersmc/modmenu/",
          "mezz/jei/",
          "dev/emi/",
          "me/shedaniel/rei/",
          "software/bernie/geckolib/",
          "com/grahambartley/shared/gametest/");
  static final List<String> NEVER_BUNDLED_MOD_IDS =
      List.of(
          "modmenu",
          "jei",
          "emi",
          "roughlyenoughitems",
          StoreDependencies.GECKOLIB,
          "grahambartley_gametest");

  private CheckConventions() {}

  static void apply(Project project, ModExtension mod) {
    SourceSet main =
        project
            .getExtensions()
            .getByType(SourceSetContainer.class)
            .getByName(SourceSet.MAIN_SOURCE_SET_NAME);

    project
        .getTasks()
        .register(
            "verifyMainSourceSideSafety",
            VerifySideSafety.class,
            task -> {
              task.setGroup("verification");
              task.setDescription("Fails if the main source set references client-only classes.");
              task.getSources().from(main.getAllJava());
              task.getClientOnlyReferences()
                  .set(withBase(CLIENT_ONLY_REFERENCES, mod.getClientOnlyReferences()));
            });

    project
        .getTasks()
        .register(
            "verifyNoBundledMods",
            VerifyNoBundledMods.class,
            task -> {
              task.setGroup("verification");
              task.setDescription(
                  "Fails if the remapped jar nests code of a mod that players install themselves.");
              task.getJar()
                  .set(
                      project
                          .getTasks()
                          .named("remapJar", AbstractArchiveTask.class)
                          .flatMap(AbstractArchiveTask::getArchiveFile));
              task.getPackages()
                  .set(withBase(NEVER_BUNDLED_PACKAGES, mod.getNeverBundledPackages()));
              task.getModIds().set(withBase(NEVER_BUNDLED_MOD_IDS, mod.getNeverBundledModIds()));
            });

    project
        .getTasks()
        .register(
            "verifyRemappedNames",
            VerifyRemappedNames.class,
            task -> {
              task.setGroup("verification");
              task.setDescription(
                  "Fails if the remapped jar still names a Minecraft class in a string.");
              task.getJar()
                  .set(
                      project
                          .getTasks()
                          .named("remapJar", AbstractArchiveTask.class)
                          .flatMap(AbstractArchiveTask::getArchiveFile));
            });

    project
        .getTasks()
        .register(
            "showGametestFailures",
            ShowGametestFailures.class,
            task -> {
              task.setGroup("verification");
              task.setDescription(
                  "Prints each failed gametest in the gametest report as a GitHub Actions"
                      + " annotation.");
              task.getReport()
                  .set(
                      project
                          .getLayout()
                          .getBuildDirectory()
                          .file(LoomConventions.GAMETEST_REPORT));
            });

    project
        .getTasks()
        .named("check")
        .configure(
            check ->
                check.dependsOn(
                    "spotlessCheck",
                    "verifyMainSourceSideSafety",
                    "verifyNoBundledMods",
                    "verifyRemappedNames",
                    "clientTest"));
  }

  private static Provider<List<String>> withBase(List<String> base, ListProperty<String> extra) {
    return extra.map(added -> Stream.concat(base.stream(), added.stream()).distinct().toList());
  }
}
