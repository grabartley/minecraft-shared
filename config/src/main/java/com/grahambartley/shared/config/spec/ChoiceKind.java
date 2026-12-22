package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.text.Text;

public record ChoiceKind<E extends Enum<E>>(Class<E> type) implements SettingKind<E> {

  public static String id(final Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }

  public static String langKey(final String langStem, final Enum<?> value) {
    return langStem + "." + id(value);
  }

  public List<E> values() {
    return List.of(type.getEnumConstants());
  }

  public Optional<E> byId(final String id) {
    return Arrays.stream(type.getEnumConstants()).filter(value -> id(value).equals(id)).findFirst();
  }

  @Override
  public Optional<E> fromJson(final JsonElement json) {
    return json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()
        ? byId(json.getAsString())
        : Optional.empty();
  }

  @Override
  public JsonElement toJson(final E value) {
    return new JsonPrimitive(id(value));
  }

  @Override
  public E normalise(final E value) {
    return value;
  }

  @Override
  public Optional<Text> problem(final E value, final SettingUnit unit) {
    return Optional.empty();
  }

  @Override
  public Optional<E> parse(final String text) {
    return byId(text.strip().toLowerCase(Locale.ROOT));
  }

  @Override
  public String text(final E value) {
    return id(value);
  }

  @Override
  public Text shown(final E value, final SettingUnit unit, final String langStem) {
    return Text.translatable(langKey(langStem, value));
  }

  @Override
  public Text hint(final E defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.defaultHint(shown(defaultValue, unit, langStem));
  }

  @Override
  public WireValue toWire(final E value) {
    return new WireValue.Word(id(value));
  }

  @Override
  public Optional<E> fromWire(final WireValue value) {
    return value instanceof WireValue.Word word ? byId(word.value()) : Optional.empty();
  }

  @Override
  public List<String> suggestions() {
    return values().stream().map(ChoiceKind::id).toList();
  }
}
