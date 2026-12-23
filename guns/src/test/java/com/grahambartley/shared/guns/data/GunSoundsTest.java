package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunSoundsTest {

  @Test
  @DisplayName("every sound is optional")
  void empty() {
    assertEquals(
        GunSounds.NONE,
        GunSounds.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
  }

  @Test
  @DisplayName("each sound reads from its own key")
  void keys() {
    final String json =
        "{\"shot\": \"a:shot\", \"far_shot\": \"a:far_shot\","
            + " \"suppressed_shot\": \"a:suppressed_shot\", \"click\": \"a:click\", \"misfire\": \"a:misfire\","
            + " \"jam\": \"a:jam\", \"unjam\": \"a:unjam\", \"cycle\": \"a:cycle\","
            + " \"charge\": \"a:charge\", \"clean\": \"a:clean\", \"interrupt\": \"a:interrupt\"}";
    final GunSounds sounds =
        GunSounds.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    assertEquals(
        new GunSounds(
            sound("shot"),
            sound("far_shot"),
            sound("suppressed_shot"),
            sound("click"),
            sound("misfire"),
            sound("jam"),
            sound("unjam"),
            sound("cycle"),
            sound("charge"),
            sound("clean"),
            sound("interrupt"),
            FeelSounds.DEFAULTS),
        sounds);
  }

  private static Optional<Identifier> sound(final String path) {
    return Optional.of(Identifier.of("a", path));
  }

  @Test
  @DisplayName("the feel sounds sit beside the others in the same block")
  void feel() {
    assertEquals(
        Identifier.of("a", "thud"),
        GunSounds.CODEC
            .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"hit\": \"a:thud\"}"))
            .getOrThrow()
            .feel()
            .hit());
  }
}
