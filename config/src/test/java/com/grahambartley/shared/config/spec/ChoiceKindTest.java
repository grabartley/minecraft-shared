package com.grahambartley.shared.config.spec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.grahambartley.shared.config.TestSpecs.Mode;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.shared.config.network.WireValue;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChoiceKindTest {

  private final ChoiceKind<Mode> kind = new ChoiceKind<>(Mode.class);

  @Test
  @DisplayName("an option is stored and typed with its lower case id")
  void ids() {
    assertEquals("owner_only", ChoiceKind.id(Mode.OWNER_ONLY));
    assertEquals(JsonParser.parseString("\"everyone\""), kind.toJson(Mode.EVERYONE));
    assertEquals(Optional.of(Mode.EVERYONE), kind.fromJson(JsonParser.parseString("\"everyone\"")));
    assertEquals(Optional.of(Mode.OWNER_ONLY), kind.parse(" OWNER_ONLY "));
    assertEquals(List.of("owner_only", "everyone"), kind.suggestions());
  }

  @Test
  @DisplayName("an unknown option or a non-string is the wrong type")
  void unknown() {
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString("\"nobody\"")));
    assertEquals(Optional.empty(), kind.fromJson(JsonParser.parseString("1")));
    assertEquals(Optional.empty(), kind.parse("nobody"));
  }

  @Test
  @DisplayName("an option is shown with its lang key under the setting, never its raw id")
  void shown() {
    assertEquals("config.x.mode.everyone", ChoiceKind.langKey("config.x.mode", Mode.EVERYONE));
    assertEquals(
        "config.x.mode.everyone",
        kind.shown(Mode.EVERYONE, SettingUnit.NONE, "config.x.mode").getString());
  }

  @Test
  @DisplayName("a value goes to the wire as its id and an unknown word is refused")
  void wire() {
    assertEquals(new WireValue.Word("everyone"), kind.toWire(Mode.EVERYONE));
    assertEquals(Optional.of(Mode.EVERYONE), kind.fromWire(new WireValue.Word("everyone")));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Word("nobody")));
    assertEquals(Optional.empty(), kind.fromWire(new WireValue.Flag(true)));
  }
}
