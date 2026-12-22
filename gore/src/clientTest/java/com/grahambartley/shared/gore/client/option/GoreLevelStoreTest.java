package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GoreLevelStoreTest {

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
    GoreLevelStore.load(config);
    assertEquals(GoreLevel.FULL, GoreLevelStore.level());
    GoreLevelStore.set(GoreLevel.OFF);
    assertEquals(GoreLevel.OFF, GoreLevelStore.level());
    assertEquals(GoreLevel.OFF, GoreOptionsFile.load(config, List.of()));
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.load(config);
    assertEquals(GoreLevel.REDUCED, GoreLevelStore.level());
  }

  @Test
  @DisplayName("a new level is announced once with the level before it, and the same level is not")
  void announcesChanges() {
    GoreLevelStore.load(config);
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.set(GoreLevel.REDUCED);
    GoreLevelStore.set(GoreLevel.OFF);
    assertEquals(List.of("full>reduced", "reduced>off"), CHANGES);
  }
}
