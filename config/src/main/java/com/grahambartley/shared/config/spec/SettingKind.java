package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;

public sealed interface SettingKind<T>
    permits BoolKind, IntegerKind, DecimalKind, ChoiceKind, IdentifierListKind {

  Optional<T> fromJson(JsonElement json);

  JsonElement toJson(T value);

  T normalise(T value);

  Optional<Text> problem(T value, SettingUnit unit);

  Optional<T> parse(String text);

  String text(T value);

  Text shown(T value, SettingUnit unit, String langStem);

  Text hint(T defaultValue, SettingUnit unit, String langStem);

  WireValue toWire(T value);

  Optional<T> fromWire(WireValue value);

  default List<String> suggestions() {
    return List.of();
  }
}
