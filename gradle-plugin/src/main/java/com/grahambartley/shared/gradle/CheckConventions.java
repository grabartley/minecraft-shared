package com.grahambartley.shared.gradle;

import org.gradle.api.Project;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.bundling.AbstractArchiveTask;

final class CheckConventions {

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
              task.getClientOnlyReferences().set(mod.getClientOnlyReferences());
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
              task.getPackages().set(mod.getNeverBundledPackages());
              task.getModIds().set(mod.getNeverBundledModIds());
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
                    "clientTest"));
  }
}
