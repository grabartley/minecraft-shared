package com.grahambartley.shared.structures.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonReaderTest {

  @TempDir Path folder;

  @Test
  void keepsWholeNumbersWholeAndDecimalsDecimal() {
    final Object read = JsonReader.parse("{\"x\":1,\"y\":1.0,\"z\":1e2,\"w\":-0,\"v\":[3,-2.5]}");
    assertEquals(
        "{\"x\": 1, \"y\": 1.0, \"z\": 100.0, \"w\": 0, \"v\": [3, -2.5]}",
        JsonWriter.spaced(read));
  }

  @Test
  void keepsKeyOrderAndNulls() throws IOException {
    final Path file = folder.resolve("a.json");
    Files.writeString(file, "{\"z\": null, \"a\": [true, \"s\"]}");
    final Map<String, Object> read = JsonReader.object(file);
    assertEquals(List.of("z", "a"), List.copyOf(read.keySet()));
    assertEquals(List.of(true, "s"), read.get("a"));
  }
}
