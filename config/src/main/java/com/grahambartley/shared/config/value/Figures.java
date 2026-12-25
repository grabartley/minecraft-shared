package com.grahambartley.shared.config.value;

import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.SettingUnit;
import java.math.BigDecimal;
import java.util.Locale;
import net.minecraft.text.Text;

public final class Figures {

  private Figures() {}

  public static String langKey(final SettingUnit unit) {
    return Config.key("unit." + name(unit));
  }

  private static String name(final SettingUnit unit) {
    return unit.name().toLowerCase(Locale.ROOT);
  }

  private static boolean attached(final SettingUnit unit) {
    return unit == SettingUnit.PERCENT;
  }

  public static String decimal(final double value) {
    if (value == 0.0D) {
      return "0";
    }
    return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
  }

  public static Text figure(final String figure, final SettingUnit unit) {
    if (unit == SettingUnit.NONE) {
      return Text.literal(figure);
    }
    return Text.translatable(langKey(unit), figure);
  }

  public static Text bare(final String figure, final SettingUnit unit) {
    return attached(unit) ? figure(figure, unit) : Text.literal(figure);
  }

  public static Text range(final String min, final String max, final SettingUnit unit) {
    final Text range = Text.translatable(Config.key("range"), bare(min, unit), bare(max, unit));
    return attached(unit) || unit == SettingUnit.NONE
        ? range
        : Text.translatable(langKey(unit), range);
  }

  public static Text atLeast(final String min, final SettingUnit unit) {
    final String key = "at_least";
    return Text.translatable(
        Config.key(unit == SettingUnit.NONE ? key : key + "." + name(unit)), min);
  }

  public static Text rangeHint(final Text range, final String fallback, final SettingUnit unit) {
    return Text.translatable(Config.key("hint.range"), range, bare(fallback, unit));
  }

  public static Text defaultHint(final Text fallback) {
    return Text.translatable(Config.key("hint.default"), fallback);
  }

  public static Text outOfRange(final Text range) {
    return Text.translatable(Config.key("reason.range"), range);
  }
}
