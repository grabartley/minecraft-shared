package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.network.WispPayload;
import java.util.Optional;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WispTest {

  private static Wisp wisp(final boolean barrel) {
    return new Wisp(
        new WispPayload(
            1, true, barrel ? Optional.of(new Vec3d(8.0, 8.0, 0.0)) : Optional.empty()));
  }

  @Test
  @DisplayName("a wisp with no barrel to start at floats where the muzzle usually is")
  void noBarrel() {
    assertTrue(wisp(false).floats(true));
  }

  @Test
  @DisplayName("a wisp waits one frame for the hand to be drawn, then floats")
  void waitsForTheHand() {
    final Wisp wisp = wisp(true);
    assertFalse(wisp.floats(true));
    assertTrue(wisp.floats(true));
  }

  @Test
  @DisplayName("a wisp whose holder was not drawn floats at once")
  void holderNotDrawn() {
    assertTrue(wisp(true).floats(false));
  }

  @Test
  @DisplayName("a wisp is over once it is placed and has nothing left to draw")
  void over() {
    final Wisp wisp = wisp(true);
    assertTrue(wisp.waits());
    assertFalse(wisp.over());
    wisp.end();
    assertFalse(wisp.waits());
    assertTrue(wisp.over());
  }
}
