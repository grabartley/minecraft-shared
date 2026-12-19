package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.spec.Setting;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.widget.ClickableWidget;

public final class CustomRows {

  private static final Map<Setting<?>, Factory> FACTORIES = new ConcurrentHashMap<>();

  private CustomRows() {}

  public static void register(final Setting<?> setting, final Factory factory) {
    if (!setting.usesCustomRow()) {
      throw new IllegalArgumentException(
          "Setting '" + setting.id() + "' must declare customRow() before a factory is registered");
    }
    FACTORIES.put(setting, factory);
  }

  static Optional<Factory> factory(final Setting<?> setting) {
    return Optional.ofNullable(FACTORIES.get(setting));
  }

  @FunctionalInterface
  public interface Factory {

    ClickableWidget create(ConfigDraft draft, Runnable edited);
  }
}
