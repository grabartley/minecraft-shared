package com.grahambartley.shared.config.world;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldConfigs {

  private static final Map<String, StoredConfig> STORES = new ConcurrentHashMap<>();
  private static volatile Path world;

  private WorldConfigs() {}

  public static synchronized void open(final Path worldRoot) {
    final Path root = worldRoot.toAbsolutePath().normalize();
    STORES.clear();
    world = root;
    ConfigRegistry.specs()
        .forEach(spec -> STORES.put(spec.modId(), StoredConfig.load(file(spec, root))));
  }

  public static synchronized void ensureOpen(final Path worldRoot) {
    if (!worldRoot.toAbsolutePath().normalize().equals(world)) {
      open(worldRoot);
    }
  }

  public static synchronized void close() {
    STORES.clear();
    world = null;
  }

  static Optional<Path> world() {
    return Optional.ofNullable(world);
  }

  public static ConfigFile file(final ConfigSpec spec, final Path worldRoot) {
    return new ConfigFile(
        worldRoot.resolve(spec.worldFile()),
        spec.worldSections(),
        spec.schemaVersion(),
        spec.legacyReader(),
        spec.legacyWorldFiles(),
        worldRoot,
        Clock.systemUTC());
  }

  public static Optional<StoredConfig> store(final ConfigSpec spec) {
    final StoredConfig existing = STORES.get(spec.modId());
    if (existing != null || world == null) {
      return Optional.ofNullable(existing);
    }
    synchronized (WorldConfigs.class) {
      return Optional.of(
          STORES.computeIfAbsent(spec.modId(), unused -> StoredConfig.load(file(spec, world))));
    }
  }

  public static ConfigValues values(final ConfigSpec spec) {
    return store(spec)
        .map(StoredConfig::values)
        .orElseGet(() -> ConfigValues.defaults(spec.worldSettings()));
  }

  public static <T> T value(final Setting<T> setting) {
    if (setting.client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a client setting and has no world value");
    }
    return values(ConfigRegistry.require(setting)).get(setting);
  }
}
