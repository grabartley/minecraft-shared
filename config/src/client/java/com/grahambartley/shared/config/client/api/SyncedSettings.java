package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.ConfigRegistry;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.SyncedConfigs;
import com.grahambartley.shared.config.spec.Declared;

public final class SyncedSettings {

  private SyncedSettings() {}

  public static <T> T value(final Setting<T> setting) {
    if (Declared.setting(setting).client()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' is a client setting, read it from ClientSettings");
    }
    return SyncedConfigs.values(ConfigRegistry.require(setting)).get(setting);
  }

  public static boolean received(final ConfigSpec spec) {
    return SyncedConfigs.synced(Declared.spec(spec));
  }

  public static ConfigValues values(final ConfigSpec spec) {
    return SyncedConfigs.values(Declared.spec(spec));
  }
}
