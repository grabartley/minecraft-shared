package com.grahambartley.shared.config.spec;

import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;

public final class Declared {

  private Declared() {}

  public static <T> DeclaredSetting<T> setting(final Setting<T> setting) {
    return (DeclaredSetting<T>) setting;
  }

  public static DeclaredSection section(final ConfigSection section) {
    return (DeclaredSection) section;
  }

  public static DeclaredSpec spec(final ConfigSpec spec) {
    return (DeclaredSpec) spec;
  }
}
