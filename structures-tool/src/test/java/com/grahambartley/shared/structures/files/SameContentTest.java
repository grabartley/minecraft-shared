package com.grahambartley.shared.structures.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.grahambartley.shared.structures.nbt.Nbt;
import com.grahambartley.shared.structures.nbt.NbtWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SameContentTest {

  @TempDir Path folder;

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

  @ParameterizedTest(name = "x={0} at level {1} against x={2} at level {3}: same {4}")
  @CsvSource({"1, 1, 1, 9, true", "1, 6, 1, 6, true", "1, 9, 2, 9, false", "3, 0, 4, 9, false"})
  void templatesMatchByPayloadWhateverTheirCompression(
      final int ourValue,
      final int ourLevel,
      final int theirValue,
      final int theirLevel,
      final boolean same)
      throws IOException {
    final Path ours = folder.resolve("a.nbt");
    final Path theirs = folder.resolve("b.nbt");
    Files.write(ours, gzip(NbtWriter.bytes(Nbt.compound("x", ourValue)), ourLevel));
    Files.write(theirs, gzip(NbtWriter.bytes(Nbt.compound("x", theirValue)), theirLevel));
    assertEquals(same, SameContent.of(ours, theirs));
  }

  @ParameterizedTest(name = "{0} against {1}: same {2}")
  @CsvSource({"'{}', '{}', true", "'{}', '{ }', false", "'[1]', '[1]', true"})
  void otherFilesMatchByteForByte(final String ours, final String theirs, final boolean same)
      throws IOException {
    Files.writeString(folder.resolve("a.json"), ours);
    Files.writeString(folder.resolve("b.json"), theirs);
    assertEquals(same, SameContent.of(folder.resolve("a.json"), folder.resolve("b.json")));
  }

  @Test
  void aShippedTemplateThatIsNotGzippedIsDifferent() throws IOException {
    final Path ours = folder.resolve("a.nbt");
    final Path theirs = folder.resolve("b.nbt");
    Files.write(ours, gzip(NbtWriter.bytes(Nbt.compound("x", 1)), 6));
    Files.write(theirs, NbtWriter.bytes(Nbt.compound("x", 1)));
    assertFalse(SameContent.of(ours, theirs));
  }
}
