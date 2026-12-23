package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.network.FlashPayload;
import java.util.Optional;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FlashTest {

  private static Flash flash(final Optional<Vec3d> barrel) {
    return new Flash(new FlashPayload(1, true, Identifier.of("a", "flash"), barrel, 0.4F), 0.0F);
  }

  @Test
  @DisplayName("a flash starts at its full size, shrinks and is gone after 2 ticks")
  void shrinks() {
    final Flash flash = flash(Optional.empty());
    flash.see(0.0F);
    assertEquals(0.2F, flash.halfWidth(0.0F, 10.0F, 1.0F), 1.0E-6F);
    flash.tick();
    assertEquals(0.15F, flash.halfWidth(0.0F, 10.0F, 1.0F), 1.0E-6F);
    assertFalse(flash.over(0.0F));
    flash.tick();
    assertTrue(flash.over(0.0F));
  }

  @ParameterizedTest(name = "{0} blocks away, zoomed {1}: {2}")
  @CsvSource({"0.1, 1.0, 0.05", "0.0, 1.0, 0.0", "0.4, 4.0, 0.05", "2.0, 1.43, 0.2"})
  @DisplayName("a flash right by the eye fills no more than half the height of the view")
  void staysSmallUpClose(final float distance, final float zoom, final float half) {
    final Flash flash = flash(Optional.empty());
    flash.see(0.0F);
    assertEquals(half, flash.halfWidth(0.0F, distance, zoom), 1.0E-6F);
  }

  @Test
  @DisplayName("a flash with no barrel place floats ahead of the holder")
  void floatsWithoutBarrel() {
    final Flash flash = flash(Optional.empty());
    flash.drawnInHand();
    assertTrue(flash.floats(true));
  }

  @Test
  @DisplayName("a flash with a barrel place floats only when no hand draws it")
  void floatsWithBarrel() {
    final Flash flash = flash(Optional.of(Vec3d.ZERO));
    assertTrue(flash.floats(false));
    assertFalse(flash.floats(true));
    flash.drawnInHand();
    assertFalse(flash.floats(false));
  }
}
