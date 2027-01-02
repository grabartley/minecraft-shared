package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.network.ConfigSync;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class SyncedConfigs {

  private static final Map<String, SettingValues> VALUES = new ConcurrentHashMap<>();
  private static final List<Consumer<String>> LISTENERS = new CopyOnWriteArrayList<>();

  private SyncedConfigs() {}

  public static boolean synced(final DeclaredSpec spec) {
    return VALUES.containsKey(spec.modId());
  }

  public static SettingValues values(final DeclaredSpec spec) {
    return Optional.ofNullable(VALUES.get(spec.modId())).orElseGet(spec::worldDefaults);
  }

  public static void accept(final WireBatch batch) {
    ConfigRegistry.spec(batch.modId())
        .flatMap(spec -> ConfigSync.apply(spec, values(spec), batch))
        .ifPresent(
            values -> {
              VALUES.put(batch.modId(), values);
              LISTENERS.forEach(listener -> listener.accept(batch.modId()));
            });
  }

  public static void clear() {
    if (VALUES.isEmpty()) {
      return;
    }
    VALUES.clear();
    LISTENERS.forEach(listener -> listener.accept(""));
  }

  public static Runnable listen(final Consumer<String> listener) {
    LISTENERS.add(listener);
    return () -> LISTENERS.remove(listener);
  }
}
