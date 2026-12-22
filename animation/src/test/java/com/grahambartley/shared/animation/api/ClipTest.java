package com.grahambartley.shared.animation.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClipTest {

  private static final Clip HISS = new Clip(Identifier.of("nightborn", "entity/player"), "hiss");

  @Test
  @DisplayName("a clip's set names an animation file in the mod's assets")
  void file() {
    assertEquals(
        Identifier.of("nightborn", "animations/entity/player.animation.json"), HISS.file());
  }

  @Test
  @DisplayName("a clip is written in data as its set and name")
  void codec() {
    final JsonPrimitive text = new JsonPrimitive("nightborn:entity/player#hiss");
    assertEquals(HISS, Clip.CODEC.parse(JsonOps.INSTANCE, text).getOrThrow());
    assertEquals(text, Clip.CODEC.encodeStart(JsonOps.INSTANCE, HISS).getOrThrow());
  }

  @ParameterizedTest
  @ValueSource(strings = {"nightborn:entity/player", "a:b#", "a:b#c#d", "Not An Id#hiss", ""})
  @DisplayName("text without one set and one name is not a clip")
  void malformed(final String text) {
    assertTrue(Clip.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(text)).isError());
  }

  @Test
  @DisplayName("a clip name cannot be empty or hold the separator")
  void badName() {
    final Identifier set = HISS.set();
    assertThrows(IllegalArgumentException.class, () -> new Clip(set, ""));
    assertThrows(IllegalArgumentException.class, () -> new Clip(set, "a#b"));
  }
}
