package com.grahambartley.shared.config.spec;

import com.google.gson.JsonElement;
import com.grahambartley.shared.config.Config;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;

public sealed interface SettingKind<T>
    permits BoolKind,
        IntegerKind,
        DecimalKind,
        ChoiceKind,
        RuntimeChoiceKind,
        IdentifierListKind,
        IdentifierFlagsKind {

  Optional<T> fromJson(JsonElement json);

  default List<String> unusable(final JsonElement json) {
    return List.of();
  }

  default Optional<T> whenUnreadable() {
    return Optional.empty();
  }

  JsonElement toJson(T value);

  T normalise(T value);

  Optional<Text> problem(T value, SettingUnit unit);

  Optional<T> parse(String text);

  default Text unreadable(final String text, final SettingUnit unit) {
    return Text.translatable(Config.key("reason.not_a_number"));
  }

  String text(T value);

  Text shown(T value, SettingUnit unit, String langStem);

  Text hint(T defaultValue, SettingUnit unit, String langStem);

  WireValue toWire(T value);

  Optional<T> fromWire(WireValue value);

  default List<String> suggestions() {
    return List.of();
  }
}
