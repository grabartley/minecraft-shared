package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunLooksTest {

  private static GunLooks parse(final String json) {
    return GunLooks.CODEC
        .codec()
        .parse(JsonOps.INSTANCE, JsonParser.parseString(json))
        .getOrThrow();
  }

  @Test
  @DisplayName("a gun that sets no looks gets the module's flash and throws out no casings")
  void defaults() {
    final GunLooks looks = parse("{}");
    assertEquals(GunLooks.DEFAULTS, looks);
    assertEquals(
        Identifier.of("gb_guns", "textures/effect/muzzle_flash.png"), looks.flashTexture());
    assertEquals(Optional.empty(), looks.casing());
    assertEquals(GunEffects.NONE, looks.effects());
  }

  @Test
  @DisplayName(
      "the flash picture, the barrel's end, the casing and the effects read from their own keys")
  void keys() {
    assertEquals(
        new GunLooks(
            Identifier.of("a", "textures/flash.png"),
            Optional.of(new Vec3d(8.0, 9.5, -2.0)),
            Optional.of(Identifier.of("a", "casing")),
            new GunEffects(
                false,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.of(MuzzleSmoke.WISP))),
        parse(
            """
            {"flash_texture": "a:textures/flash.png", "barrel": [8, 9.5, -2],
             "casing": "a:casing", "effects": {"muzzle_smoke": "wisp"}}
            """));
  }
}
