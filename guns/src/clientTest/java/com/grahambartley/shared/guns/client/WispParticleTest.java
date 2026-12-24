package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}
