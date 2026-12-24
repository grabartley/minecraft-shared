package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.guns.api.GunStat;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModSpecTest {

  @Test
  @DisplayName("a mod file names its item, its slot, its changes and what it wears into")
  void reads() {
    final String json =
        "{\"items\": \"test:suppressor\", \"slot\": \"muzzle\","
            + " \"changes\": {\"heard_at\": {\"multiply\": 0.25}}, \"worn\": \"test:worn\"}";
    assertEquals(
        new ModSpec(
            ItemMatch.item(Identifier.of("test", "suppressor")),
            "muzzle",
            StatChanges.of(GunStat.HEARD_AT, StatChange.multiply(0.25)),
            Map.of(),
            Optional.of(Identifier.of("test", "worn")),
            GunEffects.NONE),
        ModSpec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
  }

  @Test
  @DisplayName("a mod file can give the gun effects")
  void effects() {
    final String json =
        "{\"items\": \"test:optic\", \"slot\": \"sight\", \"effects\": {\"outline\": {\"range\": 20}}}";
    assertEquals(
        Optional.of(new GunEffects.Outline(20.0)),
        ModSpec.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString(json))
            .getOrThrow()
            .effects()
            .outline());
  }

  @Test
  @DisplayName(
      "a gun a mod file names takes that gun's change for a stat and the mod's own for the rest")
  void changesOnAGun() {
    final String json =
        "{\"items\": \"test:suppressor\", \"slot\": \"muzzle\","
            + " \"changes\": {\"heard_at\": {\"set\": 8}, \"damage\": {\"multiply\": 0.95}},"
            + " \"on_guns\": {\"test:rifle\": {\"heard_at\": {\"set\": 12}}}}";
    final ModSpec mod =
        ModSpec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    final StatChange damage = StatChange.multiply(0.95);
    assertEquals(
        new StatChanges(Map.of(GunStat.HEARD_AT, StatChange.set(12), GunStat.DAMAGE, damage)),
        mod.changesOn(Identifier.of("test", "rifle")));
    assertEquals(
        new StatChanges(Map.of(GunStat.HEARD_AT, StatChange.set(8), GunStat.DAMAGE, damage)),
        mod.changesOn(Identifier.of("test", "pistol")));
  }

  @Test
  @DisplayName("a mod needs a slot")
  void needsSlot() {
    assertTrue(
        ModSpec.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"items\": \"test:suppressor\"}"))
            .error()
            .isPresent());
  }
}
