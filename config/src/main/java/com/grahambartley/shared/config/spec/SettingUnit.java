package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.Config;
import java.util.Locale;

public enum SettingUnit {
  NONE(false),
  TICKS(false),
  SECONDS(false),
  MINUTES(false),
  BLOCKS(false),
  CHUNKS(false),
  HEARTS(false),
  ITEMS(false),
  TIMES(false),
  PERCENT(true);

  private final boolean attached;

  SettingUnit(final boolean attached) {
    this.attached = attached;
  }

  public boolean attached() {
    return attached;
  }

  public String langKey() {
    return Config.key("unit." + name().toLowerCase(Locale.ROOT));
  }
}
