package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.ClientConfigs;

public final class ClientSettings {

  private ClientSettings() {}

  public static <T> T value(final Setting<T> setting) {
    return ClientConfigs.value(setting);
  }
}
