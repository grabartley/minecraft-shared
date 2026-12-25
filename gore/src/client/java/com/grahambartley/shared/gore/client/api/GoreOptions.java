package com.grahambartley.shared.gore.client.api;

import com.grahambartley.shared.gore.client.option.GoreLevelStore;

public final class GoreOptions {

  private GoreOptions() {}

  public static GoreLevel level() {
    return GoreLevelStore.level();
  }

  public static void set(final GoreLevel level) {
    GoreLevelStore.use(level);
  }
}
