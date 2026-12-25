package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.text.Text;

public record DecimalKind(double min, double max, double step) implements SettingKind<Double> {

  private static final double TOLERANCE = 1.0E-9D;

  public DecimalKind {
    if (!Double.isFinite(min) || !Double.isFinite(max) || !Double.isFinite(step)) {
      throw new IllegalArgumentException("min, max and step must be finite");
    }
    if (min > max) {
      throw new IllegalArgumentException("min " + min + " is above max " + max);
    }
    if (step <= 0.0D) {
      throw new IllegalArgumentException("step must be above zero, was " + step);
    }
    if (!onStep((max - min) / step)) {
      throw new IllegalArgumentException("the range " + min + " to " + max + " is not whole steps");
    }
  }

  public long steps() {
    return Math.round((max - min) / step);
  }

  public double atStep(final int index) {
    return snap(min + index * step);
  }

  public int stepOf(final double value) {
    return (int) Math.round((normalise(value) - min) / step);
  }

  @Override
  public Optional<Double> fromJson(final JsonElement json) {
    if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
      return Optional.empty();
    }
    final double value = json.getAsDouble();
    return Double.isFinite(value) ? Optional.of(value) : Optional.empty();
  }

  @Override
  public JsonElement toJson(final Double value) {
    return new JsonPrimitive(value);
  }

  @Override
  public Double normalise(final Double value) {
    final double clamped = Math.clamp(value, min, max);
    return snap(min + Math.round((clamped - min) / step) * step);
  }

  @Override
  public Optional<Text> problem(final Double value, final SettingUnit unit) {
    if (!Double.isFinite(value)) {
      return Optional.of(Text.translatable(Config.key("reason.not_a_number")));
    }
    if (value < min - TOLERANCE || value > max + TOLERANCE) {
      return Optional.of(Figures.outOfRange(Figures.range(text(min), text(max), unit)));
    }
    if (!onStep((value - min) / step)) {
      return Optional.of(Text.translatable(Config.key("reason.step"), Figures.decimal(step)));
    }
    return Optional.empty();
  }

  @Override
  public Optional<Double> parse(final String text) {
    try {
      final double value = Double.parseDouble(text.strip());
      return Double.isFinite(value) ? Optional.of(value) : Optional.empty();
    } catch (NumberFormatException error) {
      return Optional.empty();
    }
  }

  @Override
  public String text(final Double value) {
    return Figures.decimal(value);
  }

  @Override
  public Text shown(final Double value, final SettingUnit unit, final String langStem) {
    return Figures.figure(text(value), unit);
  }

  @Override
  public Text hint(final Double defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.rangeHint(Figures.range(text(min), text(max), unit), text(defaultValue), unit);
  }

  public List<String> suggestions(final Double defaultValue) {
    return Stream.of(min, defaultValue, max).distinct().map(this::text).toList();
  }

  @Override
  public WireValue toWire(final Double value) {
    return new WireValue.Fraction(value);
  }

  @Override
  public Optional<Double> fromWire(final WireValue value) {
    return value instanceof WireValue.Fraction fraction
        ? Optional.of(fraction.value())
        : Optional.empty();
  }

  private double snap(final double value) {
    final int places = Math.max(0, BigDecimal.valueOf(step).stripTrailingZeros().scale());
    return BigDecimal.valueOf(value).setScale(places, RoundingMode.HALF_UP).doubleValue();
  }

  private static boolean onStep(final double steps) {
    return Math.abs(steps - Math.rint(steps)) < 1.0E-6D;
  }
}
