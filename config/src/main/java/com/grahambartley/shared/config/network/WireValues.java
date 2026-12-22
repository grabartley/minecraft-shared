package com.grahambartley.shared.config.network;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.value.SettingValues;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.text.Text;

public final class WireValues {

  private WireValues() {}

  public static Map<String, WireValue> of(
      final Collection<DeclaredSetting<?>> settings, final SettingValues values) {
    final Map<String, WireValue> wire = new LinkedHashMap<>();
    settings.forEach(setting -> wire.put(setting.id(), wire(setting, values.raw(setting))));
    return wire;
  }

  public static Map<String, WireValue> of(final Map<DeclaredSetting<?>, Object> values) {
    final Map<String, WireValue> wire = new LinkedHashMap<>();
    values.forEach((setting, value) -> wire.put(setting.id(), wire(setting, value)));
    return wire;
  }

  public static Resolved resolve(
      final List<DeclaredSetting<?>> scope, final Map<String, WireValue> wire) {
    final Map<String, DeclaredSetting<?>> byId = new LinkedHashMap<>();
    scope.forEach(setting -> byId.put(setting.id(), setting));
    final Map<DeclaredSetting<?>, Object> values = new LinkedHashMap<>();
    for (final Map.Entry<String, WireValue> entry : wire.entrySet()) {
      final DeclaredSetting<?> setting = byId.get(entry.getKey());
      if (setting == null) {
        return Resolved.refused(
            Text.translatable(Config.key("reason.unknown_setting"), entry.getKey()));
      }
      final Optional<?> value = value(setting, entry.getValue());
      if (value.isEmpty()) {
        return Resolved.refused(
            Text.translatable(Config.key("reason.wrong_value"), setting.label()));
      }
      if (value.get() instanceof Double number && !Double.isFinite(number)) {
        return Resolved.refused(
            Text.translatable(
                Config.key("reason.setting"),
                setting.label(),
                Text.translatable(Config.key("reason.not_a_number"))));
      }
      values.put(setting, value.get());
    }
    return new Resolved(values, Optional.empty());
  }

  private static <T> WireValue wire(final DeclaredSetting<T> setting, final Object value) {
    return setting.kind().toWire(setting.cast(value));
  }

  private static <T> Optional<T> value(final DeclaredSetting<T> setting, final WireValue wire) {
    return setting.kind().fromWire(wire);
  }

  public record Resolved(Map<DeclaredSetting<?>, Object> values, Optional<Text> refusal) {

    static Resolved refused(final Text reason) {
      return new Resolved(Map.of(), Optional.of(reason));
    }
  }
}
