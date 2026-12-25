package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WispParticleTest {

  private static final SpriteProvider NO_SPRITES =
      new SpriteProvider() {
        @Override
        public Sprite getSprite(final int age, final int maxAge) {
          return null;
        }

        @Override
        public Sprite getSprite(final Random random) {
          return null;
        }
      };

  @Test
  @DisplayName("a wisp rises, and is gone on its 10th tick")
  void gone() {
    final WispParticle wisp =
        new WispParticle(null, Vec3d.ZERO, new Vec3d(0.0, 0.03, 0.0), NO_SPRITES);
    for (int tick = 0; tick < 9; tick++) {
      final double before = wisp.getBoundingBox().minY;
      wisp.tick();
      assertTrue(wisp.getBoundingBox().minY > before);
    }
    assertTrue(wisp.isAlive());
    wisp.tick();
    assertFalse(wisp.isAlive());
  }

  @ParameterizedTest(name = "{0} ticks old: {1} blocks wide, {2} opaque")
  @CsvSource({"0, 0.1, 0.4", "5, 0.175, 0.3", "10, 0.25, 0", "12, 0.25, 0"})
  @DisplayName("a wisp widens as it fades, and is gone at 10 ticks")
  void curve(final float age, final float width, final float opacity) {
    assertEquals(width, WispParticle.width(age), 1.0E-6F);
    assertEquals(opacity, WispParticle.opacity(age), 1.0E-6F);
  }

  @Test
  @DisplayName("a wisp is never wider than a quarter of a block or more than 40% opaque")
  void limits() {
    for (float age = 0.0F; age <= 12.0F; age += 0.25F) {
      assertTrue(WispParticle.width(age) <= 0.25F);
      assertTrue(WispParticle.opacity(age) <= 0.4F);
    }
  }
}
