package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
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
}
