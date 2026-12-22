package com.grahambartley.shared.config.api;

public interface ConfigSection {

  static ConfigSection world(final String id, final Setting<?>... settings) {
    return com.grahambartley.shared.config.spec.ConfigSection.world(id, settings);
  }

  static ConfigSection client(final String id, final Setting<?>... settings) {
    return com.grahambartley.shared.config.spec.ConfigSection.client(id, settings);
  }

  ConfigSection jsonKey(String key);

  ConfigSection langKey(String key);
}
