package com.grahambartley.shared.skills.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CooldownTest {

  @Test
  @DisplayName("Time left counts down to 0 and stays there")
  void left() {
    final Cooldown cooldown = new Cooldown(150, 100);
    assertEquals(100, cooldown.ticksLeft(50));
    assertEquals(0.5F, cooldown.share(100));
    assertEquals(1, cooldown.ticksLeft(149));
    assertEquals(0, cooldown.ticksLeft(150));
    assertEquals(0, cooldown.ticksLeft(9_000));
    assertEquals(0.0F, cooldown.share(9_000));
    assertEquals(0.0F, new Cooldown(0, 0).share(0));
  }

  @Test
  @DisplayName("Cuts multiply together")
  void multiplies() {
    assertEquals(200, Cooldown.shortened(200, List.of()));
    assertEquals(150, Cooldown.shortened(200, List.of(0.25)));
    assertEquals(75, Cooldown.shortened(200, List.of(0.25, 0.5)));
  }

  @Test
  @DisplayName("Cuts never take away more than 80%")
  void limit() {
    assertEquals(40, Cooldown.shortened(200, List.of(0.8)));
    assertEquals(40, Cooldown.shortened(200, List.of(0.9)));
    assertEquals(40, Cooldown.shortened(200, List.of(0.5, 0.5, 0.5, 0.5)));
    assertEquals(40, Cooldown.shortened(200, List.of(7.0)));
  }

  @Test
  @DisplayName("A cut below 0 does not make a cooldown longer, and part ticks round up")
  void odd() {
    assertEquals(200, Cooldown.shortened(200, List.of(-1.0)));
    assertEquals(4, Cooldown.shortened(7, List.of(0.5)));
    assertEquals(0, Cooldown.shortened(0, List.of(0.5)));
  }
}
