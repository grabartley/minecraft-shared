package com.grahambartley.shared.guns.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RecoilKickTest {

  private static final float EXACT = 1.0E-5F;

  @ParameterizedTest(name = "random {0}: side {1}")
  @CsvSource({"0, -1", "0.25, -0.5", "0.5, 0", "1, 1"})
  @DisplayName("the kick goes up by the recoil every shot and aside by up to a quarter of it")
  void kick(final double random, final float side) {
    final RecoilKick kick = RecoilKick.of(4.0, 0.25, 0.75, false, random);
    assertEquals(4.0F, kick.up(), EXACT);
    assertEquals(side, kick.side(), EXACT);
  }

  @Test
  @DisplayName("sneaking scales both directions by 0.75")
  void sneaking() {
    final RecoilKick kick = RecoilKick.of(4.0, 0.25, 0.75, true, 1.0);
    assertEquals(3.0F, kick.up(), EXACT);
    assertEquals(0.75F, kick.side(), EXACT);
  }

  @Test
  @DisplayName("a gun with no recoil does not kick")
  void none() {
    assertTrue(RecoilKick.of(0.0, 0.25, 0.75, false, 0.9).none());
    assertFalse(RecoilKick.of(1.0, 0.25, 0.75, false, 0.5).none());
    assertEquals(RecoilKick.NONE, new RecoilKick(0.0F, 0.0F));
  }
}
