package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShowGametestFailuresTest {

  @TempDir Path folder;

  @Test
  void theConfiguredReportIsRead() throws IOException {
    Path report = folder.resolve("gametest-results.xml");
    Files.writeString(
        report,
        "<testsuites><testsuite><testcase name=\"vault_opens\">"
            + "<failure message=\"door stayed shut\"/></testcase></testsuite></testsuites>");

    assertEquals(
        List.of("::error title=Gametest failed::vault_opens: door stayed shut"),
        task(report).lines());
  }

  @Test
  void aMissingReportIsReportedRatherThanFailing() {
    Path report = folder.resolve("missing.xml");

    assertEquals(GametestFailures.lines(report), task(report).lines());
  }

  private ShowGametestFailures task(Path report) {
    ShowGametestFailures task =
        ProjectBuilder.builder()
            .withProjectDir(folder.resolve("project").toFile())
            .build()
            .getTasks()
            .register("show", ShowGametestFailures.class)
            .get();
    task.getReport().set(report.toFile());
    return task;
  }
}
