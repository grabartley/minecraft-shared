package com.grahambartley.shared.config.world;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.nio.file.Path;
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
        .forEach(spec -> STORES.put(spec.modId(), StoredConfig.load(ConfigFile.world(spec, root))));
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

  public static Optional<StoredConfig> store(final DeclaredSpec spec) {
    final StoredConfig existing = STORES.get(spec.modId());
    if (existing != null || world == null) {
      return Optional.ofNullable(existing);
    }
    synchronized (WorldConfigs.class) {
      return Optional.of(
          STORES.computeIfAbsent(
              spec.modId(), unused -> StoredConfig.load(ConfigFile.world(spec, world))));
    }
  }

  public static SettingValues values(final DeclaredSpec spec) {
    return store(spec)
        .map(StoredConfig::values)
        .orElseGet(() -> SettingValues.defaults(spec.worldSettings()));
  }
}
