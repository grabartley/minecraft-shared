package com.grahambartley.shared.gradle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GametestFailuresTest {

  @TempDir private Path folder;

  private Path report(final String body) throws IOException {
    final Path report = folder.resolve("gametest-results.xml");
    Files.writeString(report, "<testsuites><testsuite>" + body + "</testsuite></testsuites>");
    return report;
  }

  @Test
  @DisplayName("a failed required test is an error and a failed optional test is a warning")
  void printsEachFailure() throws IOException {
    final Path report =
        report(
            "<testcase name=\"vault_opens\"><failure message=\"door stayed shut\"/></testcase>"
                + "<testcase name=\"bell_rings\"><skipped message=\"no bell\"/></testcase>"
                + "<testcase name=\"lock_turns\"/>");

    assertEquals(
        List.of(
            "::error title=Gametest failed::vault_opens: door stayed shut",
            "::warning title=Optional gametest failed::bell_rings: no bell"),
        GametestFailures.lines(report));
  }

  @Test
  @DisplayName("a test that fails more than once prints every failure")
  void printsEveryFailureOfATest() throws IOException {
    final Path report =
        report("<testcase name=\"t\"><failure message=\"a\"/><failure message=\"b\"/></testcase>");

    assertEquals(
        List.of("::error title=Gametest failed::t: a", "::error title=Gametest failed::t: b"),
        GametestFailures.lines(report));
  }

  @Test
  @DisplayName("a report with no failures says so")
  void saysWhenNothingFailed() throws IOException {
    final Path report = report("<testcase name=\"t\"/>");

    assertEquals(List.of("No failed gametests in " + report + "."), GametestFailures.lines(report));
  }

  @Test
  @DisplayName("a missing report says so rather than failing")
  void saysWhenTheReportIsMissing() {
    final Path report = folder.resolve("missing.xml");

    assertEquals(List.of("No gametest report at " + report + "."), GametestFailures.lines(report));
  }

  @Test
  @DisplayName("an unreadable report says so rather than failing")
  void saysWhenTheReportCannotBeRead() throws IOException {
    final Path report = folder.resolve("broken.xml");
    Files.writeString(report, "<testsuites>");

    final List<String> lines = GametestFailures.lines(report);

    assertEquals(1, lines.size());
    assertTrue(lines.get(0).startsWith("Gametest report at " + report + " could not be read: "));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "' door \t stayed   shut '|door stayed shut",
        "''|no message",
        "'   '|no message",
        "50% open|50%25 open"
      })
  @DisplayName("a message is folded onto one line with percent signs escaped for Actions")
  void foldsTheMessage(final String message, final String line) {
    assertEquals(line, GametestFailures.oneLine(message));
  }

  @Test
  @DisplayName("run with no report path, it says how to call it")
  void mainNeedsTheReportPath() {
    IllegalArgumentException error =
        assertThrows(IllegalArgumentException.class, () -> GametestFailures.main(new String[0]));
    assertTrue(error.getMessage().startsWith("Usage:"), error.getMessage());
  }
}
