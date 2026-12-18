package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.gradle.api.Project;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.tasks.testing.Test;
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension;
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
  void theSharedRulesForbidComments() {
    assertTrue(QualityConventions.checkstyleConfig().contains("NoComments"));
  }

  @org.junit.jupiter.api.Test
  void spotlessFormatsJavaAndOtherFiles() {
    Project project = ModProjects.applied(folder);

    assertTrue(project.getTasks().getNames().contains("spotlessJavaCheck"));
    assertTrue(project.getTasks().getNames().contains("spotlessMiscCheck"));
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
}
