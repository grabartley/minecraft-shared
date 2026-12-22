package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

public record BoolKind() implements SettingKind<Boolean> {

  @Override
  public Optional<Boolean> fromJson(final JsonElement json) {
    return json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()
        ? Optional.of(json.getAsBoolean())
        : Optional.empty();
  }

  @Override
  public JsonElement toJson(final Boolean value) {
    return new JsonPrimitive(value);
  }

  @Override
  public Boolean normalise(final Boolean value) {
    return value;
  }

  @Override
  public Optional<Text> problem(final Boolean value, final SettingUnit unit) {
    return Optional.empty();
  }

  @Override
  public Optional<Boolean> parse(final String text) {
    return switch (text.toLowerCase(Locale.ROOT)) {
      case "true", "on" -> Optional.of(true);
      case "false", "off" -> Optional.of(false);
      default -> Optional.empty();
    };
  }

  @Override
  public String text(final Boolean value) {
    return value.toString();
  }

  @Override
  public Text shown(final Boolean value, final SettingUnit unit, final String langStem) {
    return ScreenTexts.onOrOff(value);
  }

  @Override
  public Text hint(final Boolean defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.defaultHint(ScreenTexts.onOrOff(defaultValue));
  }

  @Override
  public WireValue toWire(final Boolean value) {
    return new WireValue.Flag(value);
  }

  @Override
  public Optional<Boolean> fromWire(final WireValue value) {
    return value instanceof WireValue.Flag flag ? Optional.of(flag.value()) : Optional.empty();
  }

  @Override
  public List<String> suggestions() {
    return List.of("true", "false");
  }
}
