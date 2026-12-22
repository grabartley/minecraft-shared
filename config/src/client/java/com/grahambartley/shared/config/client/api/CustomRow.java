package com.grahambartley.shared.config.client.api;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.screen.CustomRows;
import com.grahambartley.shared.config.spec.Declared;
import net.minecraft.client.gui.widget.ClickableWidget;

@FunctionalInterface
public interface CustomRow<T> {

  static <T> void register(final Setting<T> setting, final CustomRow<T> row) {
    CustomRows.register(Declared.setting(setting), row);
  }

  ClickableWidget create(Draft<T> draft);

  interface Draft<T> {

    T value();

    void set(T value);
  }
}
