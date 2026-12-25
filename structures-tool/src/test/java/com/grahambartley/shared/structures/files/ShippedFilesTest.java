package com.grahambartley.shared.structures.files;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtFiles;
import com.grahambartley.shared.structures.nbt.NbtWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ShippedFilesTest {

  private static final FileTime OLD = FileTime.fromMillis(1_000_000L);
  private static final List<String> OWNED = List.of("structure", "missing");
  private static final String TEMPLATE = "structure/t.nbt";
  private static final String JSON = "worldgen/a.json";

  @TempDir Path generated;
  @TempDir Path shipped;

  private static void write(final Path root, final String relative, final byte[] content)
      throws IOException {
    Files.createDirectories(root.resolve(relative).getParent());
    Files.write(root.resolve(relative), content);
  }

  private static byte[] gzip(final byte[] payload, final int level) throws IOException {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (GZIPOutputStream out =
        new GZIPOutputStream(bytes) {
          {
            def.setLevel(level);
          }
        }) {
      out.write(payload);
    }
    return bytes.toByteArray();
  }

  private static List<String> split(final String list) {
    return list.isEmpty() ? List.of() : Arrays.asList(list.split(" "));
  }

  private static List<String> only(final String problem) {
    return problem.isEmpty() ? List.of() : List.of(problem);
  }

  private OutputTree generatedTemplate() {
    final OutputTree ours = new OutputTree(generated);
    ours.nbt(TEMPLATE, Nbt.compound("x", 1));
    return ours;
  }

  private OutputTree generatedJson() {
    final OutputTree ours = new OutputTree(generated);
    ours.json(JSON, "{}");
    return ours;
  }

  private void shipTemplate(final String state) {
    if (!state.equals("missing")) {
      new OutputTree(shipped).nbt(TEMPLATE, Nbt.compound("x", state.equals("same") ? 1 : 2));
    }
  }

  private void shipJson(final String text) throws IOException {
    if (!text.isEmpty()) {
      write(shipped, JSON, text.getBytes(StandardCharsets.UTF_8));
    }
  }

  @ParameterizedTest(name = "shipped {0}, stray {1}: {2}")
  @CsvSource({
    "same, '', ''",
    "changed, '', differs: structure/t.nbt",
    "missing, '', not shipped: structure/t.nbt",
    "same, structure/stray.nbt, not generated: structure/stray.nbt",
    "same, loot/x.json, ''"
  })
  void differencesNameEveryTemplateThatDoesNotMatch(
      final String state, final String stray, final String problem) throws IOException {
    final OutputTree ours = generatedTemplate();
    shipTemplate(state);
    if (!stray.isEmpty()) {
      write(shipped, stray, new byte[0]);
    }
    assertEquals(
        only(problem), ShippedFiles.differences(generated, ours.written(), shipped, OWNED));
  }

  @ParameterizedTest(name = "shipped json {0}: {1}")
  @CsvSource({"'{}', ''", "'{ }', differs: worldgen/a.json", "'', not shipped: worldgen/a.json"})
  void differencesCompareJsonFilesByteForByte(final String shippedJson, final String problem)
      throws IOException {
    final OutputTree ours = generatedJson();
    shipJson(shippedJson);
    assertEquals(
        only(problem),
        ShippedFiles.differences(generated, ours.written(), shipped, List.of("worldgen")));
  }

  @ParameterizedTest(name = "x={0} at level {1} against x={2} at level {3}: {4}")
  @CsvSource({
    "1, 1, 1, 9, ''",
    "1, 6, 1, 6, ''",
    "1, 9, 2, 9, differs: structure/t.nbt",
    "3, 0, 4, 9, differs: structure/t.nbt"
  })
  void templatesMatchByPayloadWhateverTheirCompression(
      final int ourValue,
      final int ourLevel,
      final int theirValue,
      final int theirLevel,
      final String problem)
      throws IOException {
    write(generated, TEMPLATE, gzip(NbtWriter.bytes(Nbt.compound("x", ourValue)), ourLevel));
    write(shipped, TEMPLATE, gzip(NbtWriter.bytes(Nbt.compound("x", theirValue)), theirLevel));
    assertEquals(
        only(problem), ShippedFiles.differences(generated, Set.of(TEMPLATE), shipped, OWNED));
  }

  @Test
  void aShippedTemplateThatIsNotGzippedIsDifferent() throws IOException {
    final OutputTree ours = generatedTemplate();
    write(shipped, TEMPLATE, NbtWriter.bytes(Nbt.compound("x", 1)));
    assertEquals(
        List.of("differs: " + TEMPLATE),
        ShippedFiles.differences(generated, ours.written(), shipped, OWNED));
  }

  @ParameterizedTest(name = "owning [{0}], wrote [{1}]: not generated [{2}]")
  @CsvSource({
    "structure missing, '', structure/b.json structure/x/a.json",
    "loot, '', loot/c.json",
    "missing, '', ''",
    "structure/x, '', structure/x/a.json",
    "structure structure/x, '', structure/b.json structure/x/a.json",
    "structure/x loot, '', loot/c.json structure/x/a.json",
    "structure, structure/x/a.json, structure/b.json",
    "structure, structure/b.json structure/x/a.json, ''"
  })
  void differencesListTheFilesInOwnedFoldersThatNobodyWrote(
      final String folders, final String written, final String stale) throws IOException {
    for (final String file : List.of("structure/b.json", "structure/x/a.json", "loot/c.json")) {
      write(shipped, file, new byte[0]);
      write(generated, file, new byte[0]);
    }
    assertEquals(
        split(stale).stream().map(file -> "not generated: " + file).toList(),
        ShippedFiles.differences(generated, Set.copyOf(split(written)), shipped, split(folders)));
  }

  @ParameterizedTest(name = "shipped {0}, stray {1}: rewrote {2}, deleted {3}")
  @CsvSource({
    "same, false, 0, 0",
    "changed, false, 1, 0",
    "missing, false, 1, 0",
    "same, true, 0, 1",
    "changed, true, 1, 1"
  })
  void syncMakesWhatShipsMatchWhatWasGenerated(
      final String state, final boolean stray, final int rewritten, final int deleted)
      throws IOException {
    final OutputTree ours = generatedTemplate();
    final Path template = shipped.resolve(TEMPLATE);
    shipTemplate(state);
    if (Files.exists(template)) {
      Files.setLastModifiedTime(template, OLD);
    }
    if (stray) {
      write(shipped, "structure/stray.nbt", new byte[0]);
    }
    write(shipped, "loot/keep.json", new byte[0]);
    assertEquals(
        new ShippedFiles.Synced(rewritten, deleted),
        ShippedFiles.sync(generated, ours.written(), shipped, OWNED));
    assertArrayEquals(NbtWriter.bytes(Nbt.compound("x", 1)), NbtFiles.payload(template));
    assertEquals(rewritten == 0, Files.getLastModifiedTime(template).equals(OLD));
    assertTrue(Files.notExists(shipped.resolve("structure/stray.nbt")));
    assertTrue(Files.exists(shipped.resolve("loot/keep.json")));
  }

  @ParameterizedTest(name = "shipped json {0}: rewrote {1}")
  @CsvSource({"'{}', 0", "old, 1", "'', 1"})
  void syncComparesJsonFilesByteForByte(final String shippedJson, final int rewritten)
      throws IOException {
    final OutputTree ours = generatedJson();
    shipJson(shippedJson);
    assertEquals(
        new ShippedFiles.Synced(rewritten, 0),
        ShippedFiles.sync(generated, ours.written(), shipped, List.of("worldgen")));
    assertEquals("{}", Files.readString(shipped.resolve(JSON)));
  }
}
