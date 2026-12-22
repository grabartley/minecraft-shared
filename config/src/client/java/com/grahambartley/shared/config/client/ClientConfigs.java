package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.edit.EditOutcome;
import com.grahambartley.shared.config.file.ConfigFile;
import com.grahambartley.shared.config.file.StoredConfig;
import com.grahambartley.shared.config.spec.Declared;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientConfigs {

  private static final Map<String, StoredConfig> STORES = new ConcurrentHashMap<>();

  private ClientConfigs() {}

  public static void loadAll() {
    ConfigRegistry.specs().stream().filter(ClientConfigs::stored).forEach(ClientConfigs::store);
  }

  public static SettingValues values(final DeclaredSpec spec) {
    return stored(spec) ? store(spec).values() : SettingValues.defaults(spec.clientSettings());
  }

  public static <T> T value(final Setting<T> setting) {
    if (!Declared.setting(setting).client()) {
      throw new IllegalArgumentException(
          "DeclaredSetting '" + setting.id() + "' is a world setting, read it from SyncedSettings");
    }
    return values(ConfigRegistry.require(setting)).get(setting);
  }

  public static EditOutcome edit(
      final DeclaredSpec spec, final Map<DeclaredSetting<?>, Object> edits) {
    return store(spec).edit(spec.clientSettings(), edits, "reason.client_not_saved");
  }

  private static boolean stored(final DeclaredSpec spec) {
    return !spec.clientSettings().isEmpty();
  }

  private static StoredConfig store(final DeclaredSpec spec) {
    return STORES.computeIfAbsent(
        spec.modId(),
        unused ->
            StoredConfig.load(ConfigFile.client(spec, FabricLoader.getInstance().getConfigDir())));
  }
}
