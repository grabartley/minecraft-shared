package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientConfigs {

  private static final Map<String, StoredConfig> STORES = new ConcurrentHashMap<>();

  private ClientConfigs() {}

  public static void loadAll() {
    ConfigRegistry.specs().stream().filter(ClientConfigs::stored).forEach(ClientConfigs::store);
  }

  public static ConfigFile file(final ConfigSpec spec, final Path configDir) {
    return new ConfigFile(
        configDir.resolve(spec.clientFile()),
        spec.clientSections(),
        spec.schemaVersion(),
        spec.legacyReader(),
        spec.legacyClientFiles(),
        configDir,
        Clock.systemUTC());
  }

  public static ConfigValues values(final ConfigSpec spec) {
    return stored(spec) ? store(spec).values() : ConfigValues.defaults(spec.clientSettings());
  }

  public static <T> T value(final Setting<T> setting) {
    if (!setting.client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a world setting, read it from SyncedConfigs");
    }
    return values(ConfigRegistry.require(setting)).get(setting);
  }

  public static EditOutcome edit(final ConfigSpec spec, final Map<Setting<?>, Object> edits) {
    return store(spec).edit(spec.clientSettings(), edits, "reason.client_not_saved");
  }

  private static boolean stored(final ConfigSpec spec) {
    return !spec.clientSettings().isEmpty();
  }

  private static StoredConfig store(final ConfigSpec spec) {
    return STORES.computeIfAbsent(
        spec.modId(),
        unused -> StoredConfig.load(file(spec, FabricLoader.getInstance().getConfigDir())));
  }
}
