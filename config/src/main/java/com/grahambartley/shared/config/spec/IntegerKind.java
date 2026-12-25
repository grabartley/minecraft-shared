package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.text.Text;

public record IntegerKind(int min, int max) implements SettingKind<Integer> {

  public IntegerKind {
    if (min > max) {
      throw new IllegalArgumentException("min " + min + " is above max " + max);
    }
  }

  public long steps() {
    return (long) max - min;
  }

  @Override
  public Optional<Integer> fromJson(final JsonElement json) {
    if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
      return Optional.empty();
    }
    final BigDecimal number = json.getAsBigDecimal();
    if (number.stripTrailingZeros().scale() > 0) {
      return Optional.empty();
    }
    if (number.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
      return Optional.of(Integer.MAX_VALUE);
    }
    if (number.compareTo(BigDecimal.valueOf(Integer.MIN_VALUE)) < 0) {
      return Optional.of(Integer.MIN_VALUE);
    }
    return Optional.of(number.intValueExact());
  }

  @Override
  public JsonElement toJson(final Integer value) {
    return new JsonPrimitive(value);
  }

  private static final Pattern WHOLE_NUMBER = Pattern.compile("[-+]?\\d+");

  @Override
  public Integer normalise(final Integer value) {
    return Math.clamp(value, min, max);
  }

  @Override
  public Optional<Text> problem(final Integer value, final SettingUnit unit) {
    return value < min || value > max
        ? Optional.of(Figures.outOfRange(text(min), text(max), unit))
        : Optional.empty();
  }

  @Override
  public Optional<Integer> parse(final String text) {
    try {
      return Optional.of(Integer.parseInt(text.strip()));
    } catch (NumberFormatException error) {
      return Optional.empty();
    }
  }

  @Override
  public Text unreadable(final String text, final SettingUnit unit) {
    return WHOLE_NUMBER.matcher(text.strip()).matches()
        ? Figures.outOfRange(text(min), text(max), unit)
        : SettingKind.super.unreadable(text, unit);
  }

  @Override
  public String text(final Integer value) {
    return Integer.toString(value);
  }

  @Override
  public Text shown(final Integer value, final SettingUnit unit, final String langStem) {
    return Figures.figure(text(value), unit);
  }

  @Override
  public Text hint(final Integer defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.rangeHint(text(min), text(max), text(defaultValue), unit);
  }

  public List<String> suggestions(final Integer defaultValue) {
    return Stream.of(min, defaultValue, max).distinct().map(this::text).toList();
  }

  @Override
  public WireValue toWire(final Integer value) {
    return new WireValue.Whole(value);
  }

  @Override
  public Optional<Integer> fromWire(final WireValue value) {
    return value instanceof WireValue.Whole whole ? Optional.of(whole.value()) : Optional.empty();
  }
}
