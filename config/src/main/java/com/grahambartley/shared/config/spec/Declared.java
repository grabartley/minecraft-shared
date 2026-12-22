package com.grahambartley.shared.config.spec;

public final class Declared {

  private Declared() {}

  public static <T> Setting<T> setting(
      final com.grahambartley.shared.config.api.Setting<T> setting) {
    return (Setting<T>) setting;
  }

  public static ConfigSection section(
      final com.grahambartley.shared.config.api.ConfigSection section) {
    return (ConfigSection) section;
  }

  public static ConfigSpec spec(final com.grahambartley.shared.config.api.ConfigSpec spec) {
    return (ConfigSpec) spec;
  }
}
