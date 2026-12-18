package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunNoiseTest {

  private static final Identifier SHOT = Identifier.of("test", "shot");

  @ParameterizedTest
  @ValueSource(longs = {0, 1, 42, 9_000})
  @DisplayName("each sound plays a little higher or lower, within a fifth of a step")
  void pitch(final long seed) {
    final Random random = Random.create(seed);
    for (int sample = 0; sample < 1_000; sample++) {
      final float pitch = GunNoise.variedPitch(random);
      assertTrue(
          pitch >= GunNoise.LOWEST_PITCH && pitch < GunNoise.LOWEST_PITCH + GunNoise.PITCH_SPREAD);
    }
  }

  @Test
  @DisplayName("a shot carries as far as it is heard, other sounds as far as the volume")
  void range() {
    final SoundEvent heard = GunNoise.event(SHOT, 48.0);
    assertEquals(SHOT, heard.getId());
    assertEquals(48.0F, heard.getDistanceToTravel(1.0F));
    assertEquals(16.0F, GunNoise.event(SHOT, 0.0).getDistanceToTravel(1.0F));
  }
}
