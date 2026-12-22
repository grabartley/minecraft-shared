package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.Declared;

public interface ConfigValues {

  static ConfigValues defaults(final ConfigSpec spec) {
    return com.grahambartley.shared.config.value.ConfigValues.defaults(
        Declared.spec(spec).settings());
  }

  <T> T get(Setting<T> setting);

  <T> ConfigValues with(Setting<T> setting, T value);
}
