package com.grahambartley.shared.gore.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GoreOptionsTest {

  @TempDir Path config;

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
}
