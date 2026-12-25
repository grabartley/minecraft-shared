package com.grahambartley.shared.gradle;

import com.diffplug.gradle.spotless.SpotlessExtension;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.gradle.api.Project;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.testing.Test;
import org.gradle.api.tasks.testing.logging.TestExceptionFormat;
import org.gradle.api.tasks.testing.logging.TestLogEvent;
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension;
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension;
import org.gradle.testing.jacoco.tasks.JacocoReport;

final class QualityConventions {

  static final String CHECKSTYLE_CONFIG = "checkstyle.xml";

  static final List<String> COVERED = List.of("com.grahambartley.*");
  static final List<String> NOT_COVERED = List.of("*.gametest.*");

  private QualityConventions() {}

  static void apply(Project project, SharedVersions versions) {
    project.getPluginManager().apply("checkstyle");
    project.getPluginManager().apply("jacoco");
    project.getPluginManager().apply("com.diffplug.spotless");

    CheckstyleExtension checkstyle = project.getExtensions().getByType(CheckstyleExtension.class);
    checkstyle.setToolVersion(versions.checkstyle());
    checkstyle.setConfig(project.getResources().getText().fromString(checkstyleConfig()));
    checkstyle.setMaxWarnings(0);
    checkstyle.setMaxErrors(0);

    SpotlessExtension spotless = project.getExtensions().getByType(SpotlessExtension.class);
    spotless.java(
        java -> {
          java.target("src/**/*.java");
          java.targetExclude("build/**");
          java.googleJavaFormat(versions.googleJavaFormat());
          java.removeUnusedImports();
          java.trimTrailingWhitespace();
          java.endWithNewline();
        });
    spotless.format(
        "misc",
        misc -> {
          misc.target("**/*.gradle", "**/*.md");
          misc.targetExclude(
              ".claude/**",
              "**/.claude/**",
              "build/**",
              "**/build/**",
              "**/.gradle/**",
              "**/run/**");
          misc.trimTrailingWhitespace();
          misc.leadingSpacesToTabs();
          misc.endWithNewline();
        });

    project
        .getExtensions()
        .getByType(JacocoPluginExtension.class)
        .setToolVersion(versions.jacoco());
    project
        .getTasks()
        .named("jacocoTestReport", JacocoReport.class)
        .configure(
            report -> {
              report.dependsOn("test");
              report.executionData(project.getTasks().getByName("clientTest"));
              report.sourceSets(
                  project.getExtensions().getByType(SourceSetContainer.class).getByName("client"));
              report.getReports().getXml().getRequired().set(true);
              report.getReports().getHtml().getRequired().set(true);
              report.getReports().getCsv().getRequired().set(false);
            });

    project
        .getTasks()
        .withType(Test.class)
        .configureEach(
            test -> {
              test.useJUnitPlatform();
              test.getTestLogging()
                  .events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED);
              test.getTestLogging().setExceptionFormat(TestExceptionFormat.FULL);
              JacocoTaskExtension coverage =
                  test.getExtensions().getByType(JacocoTaskExtension.class);
              coverage.setIncludes(COVERED);
              coverage.setExcludes(NOT_COVERED);
            });
    project.getTasks().named("test").configure(test -> test.finalizedBy("jacocoTestReport"));
  }

  static String checkstyleConfig() {
    try (InputStream stream = QualityConventions.class.getResourceAsStream(CHECKSTYLE_CONFIG)) {
      if (stream == null) {
        throw new IllegalStateException(CHECKSTYLE_CONFIG + " is missing from the plugin jar");
      }
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read " + CHECKSTYLE_CONFIG, e);
    }
  }
}
