package com.grahambartley.shared.structures.files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtFiles;
import com.grahambartley.shared.structures.nbt.NbtWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeneratedFilesTest {

  private static final List<String> OWNED = List.of("structure");

  @TempDir Path root;
  @TempDir Path scratch;

  private final List<String> reports = new ArrayList<>();

  private static GeneratedFiles.Generator template(final int value) {
    return (out, shipped) -> {
      out.nbt("structure/t.nbt", Nbt.compound("x", value));
      return List.of();
    };
  }

  @Test
  void writeSyncsTheTargetAndReportsWhatItDid() throws IOException {
    Files.createDirectories(root.resolve("structure"));
    Files.writeString(root.resolve("structure/stray.nbt"), "");
    final List<String> problems =
        GeneratedFiles.write(root, scratch, OWNED, template(1), reports::add);
    assertEquals(List.of(), problems);
    assertArrayEquals(
        NbtWriter.bytes(Nbt.compound("x", 1)), NbtFiles.payload(root.resolve("structure/t.nbt")));
    assertFalse(Files.exists(root.resolve("structure/stray.nbt")));
    assertEquals(List.of("Generated 1 files, rewrote 1 and deleted 1."), reports);
  }

  @Test
  void writeChangesNothingWhenTheGeneratorReportsAProblem() {
    final GeneratedFiles.Generator broken =
        (out, shipped) -> {
          out.nbt("structure/t.nbt", Nbt.compound());
          return List.of("missing key");
        };
    assertEquals(
        List.of("missing key"), GeneratedFiles.write(root, scratch, OWNED, broken, reports::add));
    assertFalse(Files.exists(root.resolve("structure/t.nbt")));
    assertTrue(reports.isEmpty());
  }

  @ParameterizedTest(name = "shipped x={0}, generated x={1}: {2}")
  @CsvSource({"1, 1, ''", "1, 2, differs: structure/t.nbt"})
  void checkComparesWhatWouldBeGeneratedWithWhatShips(
      final int shipped, final int generated, final String problem) {
    new OutputTree(root).nbt("structure/t.nbt", Nbt.compound("x", shipped));
    final List<String> problems =
        GeneratedFiles.check(root, scratch, OWNED, template(generated), reports::add);
    assertEquals(problem.isEmpty() ? List.of() : List.of(problem), problems);
    assertEquals(problem.isEmpty() ? List.of(GeneratedFiles.MATCHES) : List.of(), reports);
  }

  @Test
  void checkAddsTheGeneratorsOwnProblemsAfterTheFileDifferences() {
    final GeneratedFiles.Generator generator =
        (out, shipped) -> {
          out.nbt("structure/new.nbt", Nbt.compound());
          return List.of("missing key");
        };
    assertEquals(
        List.of("not shipped: structure/new.nbt", "missing key"),
        GeneratedFiles.check(root, scratch, OWNED, generator, reports::add));
    assertTrue(reports.isEmpty());
  }

  @Test
  void theGeneratorSeesTheShippedFolder() {
    final List<Path> seen = new ArrayList<>();
    GeneratedFiles.check(
        root,
        scratch,
        OWNED,
        (out, shipped) -> {
          seen.add(shipped);
          return List.of();
        },
        reports::add);
    assertEquals(List.of(root), seen);
  }

  @Test
  void eachRunStartsFromAnEmptyScratchFolder() throws IOException {
    Files.createDirectories(scratch.resolve("structure"));
    Files.writeString(scratch.resolve("structure/left_over.nbt"), "");
    GeneratedFiles.check(root, scratch, OWNED, template(1), reports::add);
    assertFalse(Files.exists(scratch.resolve("structure/left_over.nbt")));
    assertTrue(Files.exists(scratch.resolve("structure/t.nbt")));
  }

  @ParameterizedTest(name = "{0} generated, {1} rewritten, {2} deleted")
  @CsvSource({
    "0, 0, 0, 'Generated 0 files, rewrote 0 and deleted 0.'",
    "12, 3, 1, 'Generated 12 files, rewrote 3 and deleted 1.'"
  })
  void summarySaysWhatChanged(
      final int generated, final int rewritten, final int deleted, final String summary) {
    assertEquals(
        summary, GeneratedFiles.summary(generated, new GeneratedSync.Result(rewritten, deleted)));
  }

  @ParameterizedTest(name = "scratch {0}")
  @CsvSource({"inside", "same", "above"})
  void refusesAScratchFolderThatOverlapsTheTarget(final String where) {
    final Path target = root.resolve("data");
    final Path place =
        switch (where) {
          case "inside" -> target.resolve("scratch");
          case "same" -> target;
          default -> root;
        };
    assertThrows(
        IllegalArgumentException.class,
        () -> GeneratedFiles.write(target, place, OWNED, template(1), reports::add));
    assertThrows(
        IllegalArgumentException.class,
        () -> GeneratedFiles.check(target, place, OWNED, template(1), reports::add));
  }
}
