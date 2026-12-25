package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.diffplug.gradle.spotless.SpotlessTask;
import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.internal.project.ProjectInternal;
import org.gradle.api.plugins.quality.CheckstyleExtension;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.testing.Test;
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension;
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension;
import org.gradle.testing.jacoco.tasks.JacocoReport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class QualityConventionsTest {

  private static final String FIXTURE = "/comment-gate/CommentGateFixture.java.txt";
  private static final String RULE_ID = "NoComments";
  private static final String STANDARD =
      "https://github.com/grabartley/grabartley-plugins/blob/main/plugins/minecraft-modding/standards.md";

  private static final List<Arguments> COMMENTS =
      List.of(
          Arguments.of(3, "javadoc on the type"),
          Arguments.of(6, "a plain line comment"),
          Arguments.of(19, "a trailing comment after code"),
          Arguments.of(21, "a bare double slash carrying no text"),
          Arguments.of(23, "a block comment"),
          Arguments.of(25, "an inline block comment after code"));

  private static final List<Arguments> LITERALS =
      List.of(
          Arguments.of(7, "a url whose slashes sit inside a string"),
          Arguments.of(9, "block comment markers inside a string"),
          Arguments.of(11, "a double quote character literal"),
          Arguments.of(13, "an escaped quote followed by slashes inside a string"),
          Arguments.of(15, "the opening delimiter of a text block"),
          Arguments.of(16, "comment markers inside a text block"),
          Arguments.of(17, "the closing delimiter of a text block"));

  @TempDir static Path workspace;

  @TempDir Path folder;

  private static List<AuditEvent> violations;

  static Stream<Arguments> comments() {
    return COMMENTS.stream();
  }

  static Stream<Arguments> literals() {
    return LITERALS.stream();
  }

  @BeforeAll
  static void auditTheFixture() throws Exception {
    violations = audit(configOnDisk(), fixtureOnDisk());
  }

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
            ".claude/notes.md")) {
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

  @ParameterizedTest(name = "{0} covering {1}")
  @CsvSource({"test, main", "clientTest, client"})
  void theCoverageReportCountsEveryUnitTestTaskAndTheCodeItCovers(String task, String sourceSet)
      throws IOException {
    Path source = folder.resolve("src/" + sourceSet + "/java/com/grahambartley/Sample.java");
    Files.createDirectories(source.getParent());
    Files.writeString(source, "package com.grahambartley;\n\nclass Sample {}\n");
    Project project = ModProjects.applied(folder);
    Test tests = project.getTasks().named(task, Test.class).get();
    JacocoReport report = project.getTasks().named("jacocoTestReport", JacocoReport.class).get();

    File results = tests.getExtensions().getByType(JacocoTaskExtension.class).getDestinationFile();
    assertTrue(report.getExecutionData().getFiles().contains(results));
    assertTrue(
        report.getSourceDirectories().getAsFileTree().getFiles().stream()
            .anyMatch(file -> file.toPath().endsWith(folder.relativize(source))));
    assertTrue(
        report
            .getClassDirectories()
            .getFiles()
            .containsAll(
                project
                    .getExtensions()
                    .getByType(SourceSetContainer.class)
                    .getByName(sourceSet)
                    .getOutput()
                    .getClassesDirs()
                    .getFiles()));
  }

  @org.junit.jupiter.api.Test
  void runningOnlyTheMainTestsDoesNotRunTheClientTests() {
    Project project = ModProjects.applied(folder);
    JacocoReport report = project.getTasks().named("jacocoTestReport", JacocoReport.class).get();

    assertEquals(Set.of("test"), taskNames(report.getTaskDependencies().getDependencies(report)));
    assertEquals(
        Set.of("test", "clientTest"), taskNames(report.getMustRunAfter().getDependencies(report)));
  }

  private static Set<String> taskNames(Set<? extends Task> tasks) {
    return tasks.stream()
        .map(Task::getName)
        .filter(name -> name.toLowerCase(Locale.ROOT).endsWith("test"))
        .collect(Collectors.toSet());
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

  @ParameterizedTest(name = "line {0}, {1}")
  @MethodSource("comments")
  void everyCommentFormIsReported(int line, String form) {
    assertTrue(
        reportedLines().contains(line),
        "line " + line + " is " + form + ", and the gate failed to report it");
  }

  @ParameterizedTest(name = "line {0}, {1}")
  @MethodSource("literals")
  void noStringLiteralIsMistakenForAComment(int line, String form) {
    assertFalse(
        reportedLines().contains(line),
        "line " + line + " is " + form + ", and the gate wrongly reported it as a comment");
  }

  @org.junit.jupiter.api.Test
  void theGateReportsEveryCommentAndNothingElse() {
    assertEquals(
        COMMENTS.size(),
        violations.size(),
        "expected exactly "
            + COMMENTS.size()
            + " violations, got "
            + violations.size()
            + " at lines "
            + reportedLines());
  }

  @org.junit.jupiter.api.Test
  void everyViolationCarriesTheRuleIdSoCiOutputIsTraceable() {
    assertFalse(violations.isEmpty(), "no violations were produced, so the id proves nothing");
    assertTrue(
        violations.stream().allMatch(event -> RULE_ID.equals(event.getModuleId())),
        "a violation reached the build without the " + RULE_ID + " id");
  }

  @org.junit.jupiter.api.Test
  void everyViolationNamesTheStandardItEnforces() {
    assertFalse(violations.isEmpty(), "no violations were produced, so the message proves nothing");
    assertTrue(
        violations.stream().allMatch(event -> event.getMessage().contains(STANDARD)),
        "a violation reached the build without pointing at " + STANDARD);
  }

  private static Set<Integer> reportedLines() {
    return violations.stream().map(AuditEvent::getLine).collect(Collectors.toSet());
  }

  private static File configOnDisk() throws IOException {
    Path target = workspace.resolve("checkstyle.xml");
    Files.writeString(target, QualityConventions.checkstyleConfig());
    return target.toFile();
  }

  private static File fixtureOnDisk() throws IOException {
    Path target = workspace.resolve("CommentGateFixture.java");
    try (InputStream source = QualityConventionsTest.class.getResourceAsStream(FIXTURE)) {
      assertNotNull(source, FIXTURE + " is missing from the test resources");
      Files.copy(source, target);
    }
    return target.toFile();
  }

  private static List<AuditEvent> audit(File config, File subject) throws Exception {
    Configuration configuration =
        ConfigurationLoader.loadConfiguration(
            config.getPath(), new PropertiesExpander(System.getProperties()));
    Checker checker = new Checker();
    List<AuditEvent> collected = new ArrayList<>();
    try {
      checker.setModuleClassLoader(Checker.class.getClassLoader());
      checker.configure(configuration);
      checker.addListener(new Collector(collected));
      checker.process(List.of(subject));
    } finally {
      checker.destroy();
    }
    return collected;
  }

  private record Collector(List<AuditEvent> collected) implements AuditListener {

    @Override
    public void addError(AuditEvent event) {
      collected.add(event);
    }

    @Override
    public void addException(AuditEvent event, Throwable throwable) {
      throw new IllegalStateException("checkstyle failed to audit the fixture", throwable);
    }

    @Override
    public void auditStarted(AuditEvent event) {}

    @Override
    public void auditFinished(AuditEvent event) {}

    @Override
    public void fileStarted(AuditEvent event) {}

    @Override
    public void fileFinished(AuditEvent event) {}
  }
}
