package com.grahambartley.shared.datafiles.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.testsupport.FakeFiles;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DataFilesTest {

  private static final Identifier GOOD = Identifier.of("test", "good");
  private static final Identifier BAD = Identifier.of("test", "bad");

  private final List<String> problems = new ArrayList<>();
  private final DataFiles files = new DataFiles("sizes", problems::add);

  private void assertOnlyBadSkipped() {
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("Skipped sizes test:bad: "));
  }

  @Test
  @DisplayName("every file of a folder is read by its id, and one that is not JSON is named")
  void json() {
    final FakeFiles pack =
        new FakeFiles(
            Map.of(
                Identifier.of("test", "sizes/good.json"), "[1, 2]",
                Identifier.of("test", "sizes/bad.json"), "{",
                Identifier.of("test", "other/good.json"), "3"));
    assertEquals(Map.of(GOOD, JsonParser.parseString("[1, 2]")), files.json(pack, "sizes"));
    assertOnlyBadSkipped();
  }

  @Test
  @DisplayName("a file that is only partly right is left out whole and named")
  void decoded() {
    assertEquals(
        Map.of(GOOD, List.of(1, 2)),
        files.decoded(
            Map.of(GOOD, JsonParser.parseString("[1, 2]"), BAD, JsonParser.parseString("[1, {}]")),
            Codec.INT.listOf()));
    assertOnlyBadSkipped();
  }

  @Test
  @DisplayName("a folder is decoded, and a file with a mistake is left out and named with its pack")
  void read() {
    final FakeFiles pack =
        new FakeFiles(
            Map.of(
                Identifier.of("test", "sizes/good.json"), "[1, 2]",
                Identifier.of("test", "sizes/bad.json"), "[1, {}]"));
    assertEquals(Map.of(GOOD, List.of(1, 2)), files.read(pack, "sizes", Codec.INT.listOf()));
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("Skipped sizes test:bad in pack 0: "));
  }

  @Test
  @DisplayName("the file of the highest pack wins")
  void highestPackWins() {
    final Identifier file = Identifier.of("test", "sizes/good.json");
    final FakeFiles packs = new FakeFiles(List.of(Map.of(file, "1"), Map.of(file, "2")));
    assertEquals(Map.of(GOOD, 2), files.read(packs, "sizes", Codec.INT));
    assertEquals(List.of(), problems);
  }

  @Test
  @DisplayName("a broken file in a higher pack leaves the one below it in use")
  void brokenOverride() {
    final Identifier file = Identifier.of("test", "sizes/good.json");
    final FakeFiles packs = new FakeFiles(List.of(Map.of(file, "1"), Map.of(file, "{")));
    assertEquals(Map.of(GOOD, 1), files.read(packs, "sizes", Codec.INT));
    assertEquals(1, problems.size());
    assertTrue(problems.getFirst().startsWith("Skipped sizes test:good in pack 1: "));
  }

  @Test
  @DisplayName("a codec that throws skips its file and no other")
  void throwingCodec() {
    final Codec<Integer> even =
        Codec.INT.xmap(
            value -> {
              if (value % 2 != 0) {
                throw new IllegalArgumentException(value + " is odd");
              }
              return value;
            },
            value -> value);
    assertEquals(
        Map.of(GOOD, 2),
        files.decoded(
            Map.of(GOOD, JsonParser.parseString("2"), BAD, JsonParser.parseString("3")), even));
    assertOnlyBadSkipped();
    assertTrue(problems.getFirst().endsWith("3 is odd"));
  }
}
