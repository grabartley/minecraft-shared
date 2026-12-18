package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.edit.ConfigEdits;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.ConfigSpec;
import com.grahambartley.shared.config.spec.Setting;
import com.grahambartley.shared.config.value.ConfigValues;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;

public final class ClientConfigs {

  private static final Map<String, StoredConfig> STORES = new ConcurrentHashMap<>();

  private ClientConfigs() {}

  public static void loadAll() {
    ConfigRegistry.specs().forEach(ClientConfigs::store);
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
    return spec.clientSettings().isEmpty()
        ? ConfigValues.defaults(spec.clientSettings())
        : store(spec).values();
  }

  public static <T> T value(final Setting<T> setting) {
    if (!setting.client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a world setting, read it from SyncedConfigs");
    }
    return values(ConfigRegistry.require(setting)).get(setting);
  }

  public static EditOutcome edit(final ConfigSpec spec, final Map<Setting<?>, Object> edits) {
    final StoredConfig store = store(spec);
    if (store.locked()) {
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.newer_file")));
    }
    final EditOutcome outcome = ConfigEdits.apply(spec.clientSettings(), store.values(), edits);
    if (!(outcome instanceof EditOutcome.Accepted accepted) || accepted.changed().isEmpty()) {
      return outcome;
    }
    try {
      store.commit(accepted.values());
    } catch (IOException error) {
      Config.LOGGER.error("Could not save {}: {}", store.file().path(), error.getMessage());
      return new EditOutcome.Rejected(Text.translatable(Config.key("reason.client_not_saved")));
    }
    accepted.changed().forEach(setting -> setting.changed(accepted.values().raw(setting)));
    return outcome;
  }

  private static StoredConfig store(final ConfigSpec spec) {
    return STORES.computeIfAbsent(
        spec.modId(),
        unused -> StoredConfig.load(file(spec, FabricLoader.getInstance().getConfigDir())));
  }
}
