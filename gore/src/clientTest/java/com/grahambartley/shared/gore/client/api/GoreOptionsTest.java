package com.grahambartley.shared.gore.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.api.ConfigFiles;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

class GoreOptionsTest {

  @TempDir Path config;

  @Test
  @DisplayName("a level set from code is saved, used and announced")
  void sets() {
    final List<GoreLevel> heard = new ArrayList<>();
    GoreClientEvents.LEVEL_CHANGED.register((before, after) -> heard.add(after));
    GoreConfig.SPEC.register();
    final FabricLoader loader = mock(FabricLoader.class);
    when(loader.getConfigDir()).thenReturn(config);
    try (MockedStatic<FabricLoader> loaders = mockStatic(FabricLoader.class)) {
      loaders.when(FabricLoader::getInstance).thenReturn(loader);
      GoreOptions.set(GoreLevel.OFF);
      assertEquals(GoreLevel.OFF, GoreOptions.level());
      GoreOptions.set(GoreLevel.FULL);
    }
    assertEquals(GoreLevel.FULL, GoreOptions.level());
    assertEquals(List.of(GoreLevel.OFF, GoreLevel.FULL), heard);
    assertEquals(
        GoreLevel.FULL, ConfigFiles.loadClient(GoreConfig.SPEC, config).get(GoreConfig.LEVEL));
  }
}
