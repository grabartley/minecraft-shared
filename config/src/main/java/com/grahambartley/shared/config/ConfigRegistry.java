package com.grahambartley.shared.config;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ConfigRegistry {

  private static final Map<String, DeclaredSpec> SPECS = new LinkedHashMap<>();

  private ConfigRegistry() {}

  public static synchronized DeclaredSpec register(final DeclaredSpec spec) {
    if (SPECS.containsKey(spec.modId())) {
      throw new IllegalStateException(
          "A config spec for '" + spec.modId() + "' is already registered");
    }
    SPECS.put(spec.modId(), spec);
    return spec;
  }

  public static synchronized List<DeclaredSpec> specs() {
    return List.copyOf(SPECS.values());
  }

  public static synchronized Optional<DeclaredSpec> spec(final String modId) {
    return Optional.ofNullable(SPECS.get(modId));
  }

  public static DeclaredSpec require(final Setting<?> declared) {
    final DeclaredSetting<?> setting = Declared.setting(declared);
    if (setting.section() == null) {
      throw new IllegalStateException("DeclaredSetting '" + setting.id() + "' belongs to no spec");
    }
    return spec(setting.section().modId())
        .orElseThrow(
            () ->
                new IllegalStateException(
                    "The spec of '" + setting.section().modId() + "' is not registered"));
  }
}
