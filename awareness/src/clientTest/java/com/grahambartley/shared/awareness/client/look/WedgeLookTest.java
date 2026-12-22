package com.grahambartley.shared.awareness.client.look;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.awareness.level.AwarenessState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WedgeLookTest {

  @Test
  void suspiciousIsSolidYellowWithAnOutline() {
    assertEquals(AwarenessColours.YELLOW, WedgeLook.fillColour(AwarenessState.SUSPICIOUS));
    assertEquals(1.0F, WedgeLook.fillAlpha(AwarenessState.SUSPICIOUS));
    assertTrue(WedgeLook.outlined(AwarenessState.SUSPICIOUS));
  }

  @Test
  void searchingIsOrangeAtFortyPercentWithAnOutline() {
    assertEquals(AwarenessColours.ORANGE, WedgeLook.fillColour(AwarenessState.SEARCHING));
    assertEquals(0.4F, WedgeLook.fillAlpha(AwarenessState.SEARCHING));
    assertTrue(WedgeLook.outlined(AwarenessState.SEARCHING));
  }

  @Test
  void alertedIsSolidRedWithNoOutline() {
    assertEquals(AwarenessColours.RED, WedgeLook.fillColour(AwarenessState.ALERTED));
    assertEquals(1.0F, WedgeLook.fillAlpha(AwarenessState.ALERTED));
    assertFalse(WedgeLook.outlined(AwarenessState.ALERTED));
  }

  @ParameterizedTest
  @CsvSource({
    "-1.0, 1.0",
    "0.0, 1.0",
    "2.5, 0.5",
    "5.0, 0.0",
    "7.5, 0.5",
    "10.0, 1.0",
    "15.0, 0.0",
    "19.0, 0.8",
    "20.0, 1.0",
    "100.0, 1.0"
  })
  void flashesTwiceAtAQuarterSecondEachWay(final float ticks, final float alpha) {
    assertEquals(alpha, WedgeLook.flashAlpha(ticks), 1.0e-5F);
  }

  @ParameterizedTest
  @CsvSource({"1.0, -1", "0.0, 0", "0.5, 0x80", "2.0, -1", "-1.0, 0"})
  void packsAlphaIntoTheTopByte(final float alpha, final int top) {
    final int argb = WedgeLook.argb(0x123456, alpha);
    assertEquals(0x123456, argb & 0xFFFFFF);
    assertEquals(top & 0xFF, argb >>> 24);
  }
}
