package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.animation.api.Clip;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PowerTest {

  @Test
  @DisplayName("A power needs only its effects")
  void least() {
    final Power power = TestEffect.power("");
    assertEquals(List.of(new TestEffect(1)), power.effects());
    assertEquals(0, power.cooldownTicks());
    assertEquals(0, power.castTicks());
    assertEquals(0, power.lastTicks());
    assertEquals(200, power.choiceTicks());
    assertEquals(Optional.empty(), power.clip());
    assertEquals(Optional.empty(), power.sound());
    assertEquals(Optional.empty(), power.endSound());
    assertEquals(Optional.empty(), power.cue());
  }

  @Test
  @DisplayName("Every part of a power is read")
  void full() {
    final Power power =
        TestEffect.power(
            ",cooldown_ticks:100,cast_ticks:10,last_ticks:60,choice_ticks:40,"
                + "clip:'test:powers#throw',sound:'test:start',end_sound:'test:end',cue:'test:cue'");
    assertEquals(100, power.cooldownTicks());
    assertEquals(10, power.castTicks());
    assertEquals(60, power.lastTicks());
    assertEquals(40, power.choiceTicks());
    assertEquals(Optional.of(new Clip(id("powers"), "throw")), power.clip());
    assertEquals(Optional.of(PowerSound.of(id("start"))), power.sound());
    assertEquals(Optional.of(PowerSound.of(id("end"))), power.endSound());
    assertEquals(Optional.of(id("cue")), power.cue());
    assertEquals(Optional.of(new TestEffect(1)), power.effect(TestEffect.class));
  }

  @DisplayName(
      "Times below 0 or above an hour, no time to make a second use, and a power with no effect, are refused")
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{effects:[]}",
        "{}",
        "{effects:[" + TestEffect.JSON + "],cooldown_ticks:-1}",
        "{effects:[" + TestEffect.JSON + "],last_ticks:72001}",
        "{effects:[" + TestEffect.JSON + "],choice_ticks:0}"
      })
  void refused(final String json) {
    TestEffect.TYPE.id();
    assertThrows(IllegalStateException.class, () -> parse(Power.CODEC, json));
  }
}
