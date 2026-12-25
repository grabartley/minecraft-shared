package com.grahambartley.shared.config.api;

import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.value.DerivedValues;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.function.Function;
import java.util.function.Supplier;

public interface ConfigValues {

  static ConfigValues defaults(final ConfigSpec spec) {
    return SettingValues.defaults(Declared.spec(spec).settings());
  }

  static <R> Supplier<R> derived(
      final Supplier<ConfigValues> values, final Function<ConfigValues, R> build) {
    return new DerivedValues<>(values, build);
  }

  <T> T get(Setting<T> setting);

  <T> ConfigValues with(Setting<T> setting, T value);
}
