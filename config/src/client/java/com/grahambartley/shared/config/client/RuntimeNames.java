package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class RuntimeNames {

  private static final Map<DeclaredSetting<?>, Supplier<List<String>>> NAMES =
      new ConcurrentHashMap<>();

  private RuntimeNames() {}

  public static void register(
      final DeclaredSetting<String> setting, final Supplier<List<String>> names) {
    NAMES.put(setting, names);
  }

  public static List<String> of(final DeclaredSetting<?> setting) {
    return NAMES.getOrDefault(setting, List::of).get();
  }
}
