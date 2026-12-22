package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.DeclaredSection;

public interface ConfigSection {

  static ConfigSection world(final String id, final Setting<?>... settings) {
    return DeclaredSection.world(id, settings);
  }

  static ConfigSection client(final String id, final Setting<?>... settings) {
    return DeclaredSection.client(id, settings);
  }

  ConfigSection jsonKey(String key);

  ConfigSection langKey(String key);
}
