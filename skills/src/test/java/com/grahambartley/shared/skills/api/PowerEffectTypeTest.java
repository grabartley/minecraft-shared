package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PowerEffectTypeTest {

  @Test
  @DisplayName("An effect is found by its id, and an id is taken only once")
  void registers() {
    assertEquals(Optional.of(TestEffect.TYPE), PowerEffectType.find(id("effect")));
    assertEquals(Optional.empty(), PowerEffectType.find(id("no_effect")));
    assertThrows(
        IllegalStateException.class,
        () -> PowerEffectType.register(id("effect"), MapCodec.unit(new TestEffect(1))));
  }

  @Test
  @DisplayName("The type in the file picks the codec, and an unknown one is refused")
  void dispatches() {
    TestEffect.TYPE.id();
    assertEquals(
        new TestEffect(3), parse(PowerEffectType.EFFECT_CODEC, "{type:'test:effect',size:3}"));
    assertThrows(
        IllegalStateException.class,
        () -> parse(PowerEffectType.EFFECT_CODEC, "{type:'test:no_effect'}"));
  }
}
