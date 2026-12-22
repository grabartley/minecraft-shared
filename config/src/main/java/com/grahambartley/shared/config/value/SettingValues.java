package com.grahambartley.shared.config.value;

import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class SettingValues implements ConfigValues {

  private final Map<String, Object> values;

  private SettingValues(final Map<String, Object> values) {
    this.values = Map.copyOf(values);
  }

  public static SettingValues defaults(final Collection<DeclaredSetting<?>> settings) {
    final Map<String, Object> values = new LinkedHashMap<>();
    settings.forEach(setting -> values.put(setting.id(), setting.defaultValue()));
    return new SettingValues(values);
  }

  @Override
  public <T> T get(final Setting<T> setting) {
    final Object value = values.get(setting.id());
    if (value == null) {
      throw new IllegalArgumentException("No value for setting '" + setting.id() + "'");
    }
    return Declared.setting(setting).cast(value);
  }

  public Object raw(final DeclaredSetting<?> setting) {
    return get(setting);
  }

  public boolean has(final DeclaredSetting<?> setting) {
    return values.containsKey(setting.id());
  }

  @Override
  public <T> SettingValues with(final Setting<T> setting, final T value) {
    return withRaw(Map.<DeclaredSetting<?>, Object>of(Declared.setting(setting), value));
  }

  public SettingValues withRaw(final Map<DeclaredSetting<?>, Object> changes) {
    final Map<String, Object> next = new LinkedHashMap<>(values);
    changes.forEach(
        (setting, value) -> {
          if (!values.containsKey(setting.id())) {
            throw new IllegalArgumentException("No value for setting '" + setting.id() + "'");
          }
          next.put(setting.id(), Objects.requireNonNull(value));
        });
    return new SettingValues(next);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof SettingValues that && values.equals(that.values);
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
