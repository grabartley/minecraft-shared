package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.diffplug.gradle.spotless.SpotlessTask;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gradle.api.Project;
import org.gradle.api.internal.project.ProjectInternal;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.tasks.testing.Test;
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension;
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension;
import org.gradle.testing.jacoco.tasks.JacocoReport;
import org.junit.jupiter.api.io.TempDir;

class QualityConventionsTest {

  @TempDir Path folder;

  @org.junit.jupiter.api.Test
  void checkstyleUsesTheSharedRulesAndAllowsNothing() {
    Project project = ModProjects.applied(folder);
    CheckstyleExtension checkstyle = project.getExtensions().getByType(CheckstyleExtension.class);

    assertEquals(SharedVersions.load().checkstyle(), checkstyle.getToolVersion());
    assertEquals(QualityConventions.checkstyleConfig(), checkstyle.getConfig().asString());
    assertEquals(0, checkstyle.getMaxWarnings());
    assertEquals(0, checkstyle.getMaxErrors());
  }

  @org.junit.jupiter.api.Test
  void spotlessFormatsJavaAndOtherFiles() {
    Project project = ModProjects.applied(folder);

    assertTrue(project.getTasks().getNames().contains("spotlessJavaCheck"));
    assertTrue(project.getTasks().getNames().contains("spotlessMiscCheck"));
  }

  @org.junit.jupiter.api.Test
  void miscChecksGradleAndMarkdownFilesOutsideBuildAndRunFolders() throws IOException {
    for (String file :
        List.of(
            "README.md",
            "docs/guide.md",
            "settings.gradle",
            "build/notes.md",
            "run/config/notes.md",
            ".gradle/cache.gradle",
            "sub/.gradle/cache.gradle",
            ".claude/notes.md",
            ".minecraft-shared/.github/scripts/shared.gradle")) {
      Path path = folder.resolve(file);
      Files.createDirectories(path.getParent() == null ? folder : path.getParent());
      Files.writeString(path, "text\n");
    }
    Project project = ModProjects.applied(folder);
    ((ProjectInternal) project).evaluate();
    SpotlessTask misc = project.getTasks().named("spotlessMisc", SpotlessTask.class).get();

    Set<String> checked =
        misc.getTarget().getFiles().stream()
            .map(file -> project.relativePath(file).replace('\\', '/'))
            .collect(Collectors.toSet());

    assertEquals(Set.of("README.md", "docs/guide.md", "settings.gradle"), checked);
  }

  @org.junit.jupiter.api.Test
  void testsRunOnJUnitAndProduceACoverageReport() {
    Project project = ModProjects.applied(folder);
    Test test = project.getTasks().named("test", Test.class).get();
    JacocoReport report = project.getTasks().named("jacocoTestReport", JacocoReport.class).get();

    assertEquals(
        SharedVersions.load().jacoco(),
        project.getExtensions().getByType(JacocoPluginExtension.class).getToolVersion());
    assertTrue(
        test.getFinalizedBy().getDependencies(test).stream()
            .anyMatch(task -> task.getName().equals("jacocoTestReport")));
    assertTrue(report.getReports().getXml().getRequired().get());
    assertTrue(
        test.getOptions()
            instanceof org.gradle.api.tasks.testing.junitplatform.JUnitPlatformOptions);
  }

  @org.junit.jupiter.api.Test
  void coverageWatchesTheModAndNotMinecraftOrTheGametests() {
    Project project = ModProjects.applied(folder);

    for (String name : List.of("test", "clientTest")) {
      JacocoTaskExtension coverage =
          project
              .getTasks()
              .named(name, Test.class)
              .get()
              .getExtensions()
              .getByType(JacocoTaskExtension.class);

      assertEquals(List.of("com.grahambartley.*"), coverage.getIncludes());
      assertEquals(List.of("*.gametest.*"), coverage.getExcludes());
    }
  }
}
