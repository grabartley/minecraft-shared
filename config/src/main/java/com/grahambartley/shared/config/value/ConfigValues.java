package com.grahambartley.shared.config.value;

import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.Setting;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class ConfigValues implements com.grahambartley.shared.config.api.ConfigValues {

  private final Map<String, Object> values;

  private ConfigValues(final Map<String, Object> values) {
    this.values = Map.copyOf(values);
  }

  public static ConfigValues defaults(final Collection<Setting<?>> settings) {
    final Map<String, Object> values = new LinkedHashMap<>();
    settings.forEach(setting -> values.put(setting.id(), setting.defaultValue()));
    return new ConfigValues(values);
  }

  @Override
  public <T> T get(final com.grahambartley.shared.config.api.Setting<T> setting) {
    final Object value = values.get(setting.id());
    if (value == null) {
      throw new IllegalArgumentException("No value for setting '" + setting.id() + "'");
    }
    return Declared.setting(setting).cast(value);
  }

  public Object raw(final Setting<?> setting) {
    return get(setting);
  }

  public boolean has(final Setting<?> setting) {
    return values.containsKey(setting.id());
  }

  @Override
  public <T> ConfigValues with(
      final com.grahambartley.shared.config.api.Setting<T> setting, final T value) {
    return withRaw(Map.<Setting<?>, Object>of(Declared.setting(setting), value));
  }

  public ConfigValues withRaw(final Map<Setting<?>, Object> changes) {
    final Map<String, Object> next = new LinkedHashMap<>(values);
    changes.forEach(
        (setting, value) -> {
          if (!values.containsKey(setting.id())) {
            throw new IllegalArgumentException("No value for setting '" + setting.id() + "'");
          }
          next.put(setting.id(), Objects.requireNonNull(value));
        });
    return new ConfigValues(next);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof ConfigValues that && values.equals(that.values);
  }

  @Override
  public int hashCode() {
    return values.hashCode();
  }

  @Override
  public String toString() {
    return values.toString();
  }
}
