package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.api.GunStat;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AmmoSpecTest {

  @Test
  @DisplayName("an ammo file names its rounds and how they change the gun")
  void reads() {
    final String json =
        "{\"items\": \"#c:ammunition/silver\", \"changes\": {\"damage\": {\"multiply\": 1.5}}}";
    assertEquals(
        new AmmoSpec(
            new ItemMatch(Identifier.of("c", "ammunition/silver"), true),
            StatChanges.of(GunStat.DAMAGE, StatChange.multiply(1.5)),
            GunEffects.NONE),
        AmmoSpec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
  }

  @Test
  @DisplayName("ammo with no changes changes nothing")
  void noChanges() {
    assertEquals(
        StatChanges.NONE,
        AmmoSpec.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"items\": \"minecraft:arrow\"}"))
            .getOrThrow()
            .changes());
  }

  @Test
  @DisplayName("an ammo file can give its round effects")
  void effects() {
    final String json = "{\"items\": \"minecraft:arrow\", \"effects\": {\"non_lethal\": true}}";
    assertTrue(
        AmmoSpec.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString(json))
            .getOrThrow()
            .effects()
            .nonLethal());
  }
}
