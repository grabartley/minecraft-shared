package com.grahambartley.shared.config.client.screen;

import com.grahambartley.shared.config.client.api.CustomRow;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.widget.ClickableWidget;

public final class CustomRows {

  private static final Map<DeclaredSetting<?>, CustomRow<?>> ROWS = new ConcurrentHashMap<>();

  private CustomRows() {}

  public static <T> void register(final DeclaredSetting<T> setting, final CustomRow<T> row) {
    if (!setting.usesCustomRow()) {
      throw new IllegalArgumentException(
          "DeclaredSetting '"
              + setting.id()
              + "' must declare customRow() before a row is registered");
    }
    ROWS.put(setting, row);
  }

  @SuppressWarnings("unchecked")
  static <T> ClickableWidget create(
      final DeclaredSetting<T> setting, final ConfigDraft draft, final Runnable edited) {
    final CustomRow<T> row = (CustomRow<T>) ROWS.get(setting);
    if (row == null) {
      throw new IllegalStateException(
          "DeclaredSetting '" + setting.id() + "' has no custom row registered");
    }
    return row.create(
        new CustomRow.Draft<>() {

          @Override
          public T value() {
            return draft.get(setting);
          }

          @Override
          public void set(final T value) {
            draft.set(setting, value);
            edited.run();
          }
        });
  }
}
