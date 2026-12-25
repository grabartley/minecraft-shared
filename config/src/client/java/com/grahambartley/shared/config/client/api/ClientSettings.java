package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.ClientConfigs;
import java.util.Optional;
import net.minecraft.text.Text;

public final class ClientSettings {

  private ClientSettings() {}

  public static <T> T value(final Setting<T> setting) {
    return ClientConfigs.value(setting);
  }

  public static <T> Optional<Text> set(final Setting<T> setting, final T value) {
    return ClientConfigs.set(setting, value);
  }
}
