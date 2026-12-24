package com.grahambartley.shared.config.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.config.client.api.CustomRow;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CustomRowsTest {

  private static ConfigDraft draft(final DeclaredSetting<Integer> setting) {
    final DeclaredSpec spec =
        DeclaredSpec.builder("custom_rows").clientSection("general", setting).build();
    return new ConfigDraft(
        spec,
        List.of(),
        shown -> SettingValues.defaults(shown.clientSettings()),
        SettingValues.defaults(spec.worldSettings()),
        false);
  }

  @Test
  @DisplayName("a row can only be registered for a setting that declared a custom row")
  void refusesPlainSetting() {
    final DeclaredSetting<Boolean> plain = DeclaredSetting.bool("plain", true);
    assertThrows(IllegalArgumentException.class, () -> CustomRow.register(plain, row -> null));
  }

  @Test
  @DisplayName("a registered row reads and edits its own setting, and the screen hears each edit")
  void editsItsSetting() {
    final DeclaredSetting<Integer> custom = DeclaredSetting.integer("custom", 3, 0, 10).customRow();
    final AtomicReference<CustomRow.Draft<Integer>> given = new AtomicReference<>();
    CustomRow.register(
        custom,
        row -> {
          given.set(row);
          return null;
        });
    final ConfigDraft draft = draft(custom);
    final AtomicInteger edits = new AtomicInteger();

    CustomRows.create(custom, draft, edits::incrementAndGet);
    assertEquals(3, given.get().value());
    given.get().set(7);

    assertEquals(7, given.get().value());
    assertEquals(7, draft.get(custom));
    assertEquals(1, edits.get());
  }

  @Test
  @DisplayName("a setting with a custom row that no mod registered is a programming error")
  void refusesAMissingRow() {
    final DeclaredSetting<Integer> custom =
        DeclaredSetting.integer("missing", 3, 0, 10).customRow();
    final ConfigDraft draft = draft(custom);
    assertThrows(IllegalStateException.class, () -> CustomRows.create(custom, draft, () -> {}));
  }
}
