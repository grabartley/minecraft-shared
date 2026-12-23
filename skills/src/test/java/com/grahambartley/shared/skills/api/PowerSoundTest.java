package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PowerSoundTest {

  @Test
  @DisplayName("A sound is an id alone or an id with its volume, pitch and shift")
  void read() {
    assertEquals(
        new PowerSound(id("whoosh"), 1, 1, 0.1F), parse(PowerSound.CODEC, "'test:whoosh'"));
    assertEquals(
        new PowerSound(id("whoosh"), 0.5F, 1.5F, 0.25F),
        parse(PowerSound.CODEC, "{id:'test:whoosh',volume:0.5,pitch:1.5,pitch_spread:0.25}"));
  }

  @DisplayName("Numbers the game cannot play are refused")
  @ParameterizedTest
  @ValueSource(strings = {"volume:5", "volume:-1", "pitch:0.4", "pitch:2.1", "pitch_spread:0.6"})
  void refused(final String field) {
    assertThrows(
        IllegalStateException.class,
        () -> parse(PowerSound.CODEC, "{id:'test:whoosh'," + field + "}"));
  }

  @Test
  @DisplayName("The pitch shifts both ways by the spread and stays playable")
  void shifts() {
    final PowerSound sound = new PowerSound(id("whoosh"), 1, 1, 0.25F);
    assertEquals(0.75F, sound.pitchFor(0.0F));
    assertEquals(1.0F, sound.pitchFor(0.5F));
    assertEquals(1.25F, sound.pitchFor(1.0F));
    assertEquals(2.0F, new PowerSound(id("whoosh"), 1, 1.9F, 0.5F).pitchFor(1.0F));
  }
}
