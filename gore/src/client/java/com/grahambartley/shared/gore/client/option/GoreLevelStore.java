package com.grahambartley.shared.gore.client.option;

import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.migration.Adoptions;
import java.nio.file.Path;

public final class GoreLevelStore {

  private static volatile GoreLevel level = GoreLevel.FULL;
  private static volatile Path file;

  private GoreLevelStore() {}

  public static void load(final Path config) {
    file = GoreOptionsFile.file(config);
    level = GoreOptionsFile.load(config, Adoptions.legacyClientLevels());
  }

  public static GoreLevel level() {
    return level;
  }

  public static void set(final GoreLevel next) {
    final GoreLevel before = level;
    level = next;
    if (file != null) {
      GoreOptionsFile.write(file, next);
    }
    if (before != next) {
      GoreClientEvents.LEVEL_CHANGED.invoker().changed(before, next);
    }
  }
}
