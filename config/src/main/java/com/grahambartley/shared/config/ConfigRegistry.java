package com.grahambartley.shared.config;

import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.Setting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ConfigRegistry {

  private static final Map<String, ConfigSpec> SPECS = new LinkedHashMap<>();

  private ConfigRegistry() {}

  public static synchronized ConfigSpec register(final ConfigSpec spec) {
    if (SPECS.containsKey(spec.modId())) {
      throw new IllegalStateException(
          "A config spec for '" + spec.modId() + "' is already registered");
    }
    SPECS.put(spec.modId(), spec);
    return spec;
  }

  public static synchronized List<ConfigSpec> specs() {
    return List.copyOf(SPECS.values());
  }

  public static synchronized Optional<ConfigSpec> spec(final String modId) {
    return Optional.ofNullable(SPECS.get(modId));
  }

  public static ConfigSpec require(final com.grahambartley.shared.config.api.Setting<?> declared) {
    final Setting<?> setting = Declared.setting(declared);
    if (setting.section() == null) {
      throw new IllegalStateException("Setting '" + setting.id() + "' belongs to no spec");
    }
    return spec(setting.section().modId())
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "The spec of '" + setting.section().modId() + "' is not registered"));
  }
}
