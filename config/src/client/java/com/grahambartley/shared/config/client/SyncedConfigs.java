package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.network.WireBatch;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.network.WireValues;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class SyncedConfigs {

  private static final Map<String, ConfigValues> VALUES = new ConcurrentHashMap<>();
  private static final List<Consumer<String>> LISTENERS = new CopyOnWriteArrayList<>();

  private SyncedConfigs() {}

  public static boolean synced(final ConfigSpec spec) {
    return VALUES.containsKey(spec.modId());
  }

  public static ConfigValues values(final ConfigSpec spec) {
    return Optional.ofNullable(VALUES.get(spec.modId()))
        .orElseGet(() -> ConfigValues.defaults(spec.worldSettings()));
  }

  public static <T> T value(final Setting<T> setting) {
    if (setting.client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a client setting, read it from ClientConfigs");
    }
    return values(ConfigRegistry.require(setting)).get(setting);
  }

  public static void accept(final WireBatch batch) {
    final Optional<ConfigSpec> spec = ConfigRegistry.spec(batch.modId());
    if (spec.isEmpty()) {
      return;
    }
    final List<Setting<?>> scope = spec.get().worldSettings();
    final Map<String, WireValue> known =
        batch.values().entrySet().stream()
            .filter(entry -> spec.get().setting(entry.getKey()).filter(scope::contains).isPresent())
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    final WireValues.Resolved resolved = WireValues.resolve(scope, known);
    if (resolved.refusal().isPresent()) {
      Config.LOGGER.warn(
          "Ignored settings from the server for {}: {}",
          batch.modId(),
          resolved.refusal().get().getString());
      return;
    }
    final ConfigValues base = batch.full() ? ConfigValues.defaults(scope) : values(spec.get());
    VALUES.put(batch.modId(), base.withRaw(normalised(resolved.values())));
    LISTENERS.forEach(listener -> listener.accept(batch.modId()));
  }

  private static Map<Setting<?>, Object> normalised(final Map<Setting<?>, Object> values) {
    final Map<Setting<?>, Object> result = new LinkedHashMap<>();
    values.forEach((setting, value) -> result.put(setting, normalise(setting, value)));
    return result;
  }

  private static <T> T normalise(final Setting<T> setting, final Object value) {
    return setting.kind().normalise(setting.cast(value));
  }

  public static void clear() {
    VALUES.clear();
    LISTENERS.forEach(listener -> listener.accept(""));
  }

  public static Runnable listen(final Consumer<String> listener) {
    LISTENERS.add(listener);
    return () -> LISTENERS.remove(listener);
  }
}
