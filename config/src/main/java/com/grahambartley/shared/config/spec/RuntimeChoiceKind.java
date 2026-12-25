package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.ConfigWire;
import com.grahambartley.shared.config.network.WireValue;
import com.grahambartley.shared.config.value.Figures;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.text.Text;
import org.apache.commons.lang3.StringUtils;

public record RuntimeChoiceKind() implements SettingKind<String> {

  public static final String UNSET = "";
  private static final String UNSET_WORD = "default";

  public static String unsetLangKey(final String langStem) {
    return langStem + "." + UNSET_WORD;
  }

  public static List<String> options(
      final List<String> names, final String saved, final String current) {
    return Stream.of(Stream.of(UNSET), names.stream(), Stream.of(saved, current))
        .flatMap(part -> part)
        .distinct()
        .toList();
  }

  @Override
  public Optional<String> fromJson(final JsonElement json) {
    return json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()
        ? Optional.of(json.getAsString()).filter(RuntimeChoiceKind::fits)
        : Optional.empty();
  }

  @Override
  public JsonElement toJson(final String value) {
    return new JsonPrimitive(value);
  }

  @Override
  public String normalise(final String value) {
    return value;
  }

  @Override
  public Optional<Text> problem(final String value, final SettingUnit unit) {
    return fits(value)
        ? Optional.empty()
        : Optional.of(Text.translatable(Config.key("reason.too_long"), ConfigWire.MAX_WORD));
  }

  private static boolean fits(final String value) {
    return value.length() <= ConfigWire.MAX_WORD;
  }

  @Override
  public Optional<String> parse(final String text) {
    return Optional.of(text.strip().equalsIgnoreCase(UNSET_WORD) ? UNSET : text);
  }

  public String typed(final String text, final List<String> names) {
    final String spaced = StringUtils.normalizeSpace(text);
    if (spaced.equals(UNSET_WORD) || names.contains(text)) {
      return text;
    }
    return names.stream()
        .filter(name -> StringUtils.normalizeSpace(name).equals(spaced))
        .findFirst()
        .orElse(text);
  }

  @Override
  public String text(final String value) {
    return value.equals(UNSET) ? UNSET_WORD : value;
  }

  @Override
  public Text shown(final String value, final SettingUnit unit, final String langStem) {
    return value.equals(UNSET) ? Text.translatable(unsetLangKey(langStem)) : Text.literal(value);
  }

  @Override
  public Text hint(final String defaultValue, final SettingUnit unit, final String langStem) {
    return Figures.defaultHint(shown(defaultValue, unit, langStem));
  }

  @Override
  public WireValue toWire(final String value) {
    return new WireValue.Word(value);
  }

  @Override
  public Optional<String> fromWire(final WireValue value) {
    return value instanceof WireValue.Word word ? Optional.of(word.value()) : Optional.empty();
  }

  @Override
  public List<String> suggestions() {
    return List.of(UNSET_WORD);
  }
}
