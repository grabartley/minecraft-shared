package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GoreOptionsTest {

  private static final List<String> CHANGES = new ArrayList<>();

  @TempDir Path config;

  @BeforeAll
  static void listen() {
    GoreClientEvents.LEVEL_CHANGED.register(
        (before, after) -> CHANGES.add(before.id() + ">" + after.id()));
  }

  @BeforeEach
  void forget() {
    CHANGES.clear();
  }

  @Test
  @DisplayName("a level set is used at once and kept for the next start")
  void setKeeps() throws IOException {
    GoreOptions.load(config);
    assertEquals(GoreLevel.FULL, GoreOptions.level());
    GoreOptions.set(GoreLevel.OFF);
    assertEquals(GoreLevel.OFF, GoreOptions.level());
    assertEquals(GoreLevel.OFF, GoreOptionsFile.load(config, List.of()));
    GoreOptions.set(GoreLevel.REDUCED);
    GoreOptions.load(config);
    assertEquals(GoreLevel.REDUCED, GoreOptions.level());
  }

  @Test
  @DisplayName("a new level is announced once with the level before it, and the same level is not")
  void announcesChanges() {
    GoreOptions.load(config);
    GoreOptions.set(GoreLevel.REDUCED);
    GoreOptions.set(GoreLevel.REDUCED);
    GoreOptions.set(GoreLevel.OFF);
    assertEquals(List.of("full>reduced", "reduced>off"), CHANGES);
  }
}
