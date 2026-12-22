package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.value.SettingValues;

public interface ConfigValues {

  static ConfigValues defaults(final ConfigSpec spec) {
    return SettingValues.defaults(Declared.spec(spec).settings());
  }

  <T> T get(Setting<T> setting);

  <T> ConfigValues with(Setting<T> setting, T value);
}
