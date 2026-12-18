package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.data.GunSounds;
import java.util.Optional;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

  @ParameterizedTest(name = "{0} of {1} blocks: {2}")
  @CsvSource({"0, 48, 0", "12, 48, 0.25", "24, 48, 0.5", "48, 48, 1", "60, 48, 1", "10, 0, 0"})
  @DisplayName("the far shot takes over from the near shot as the listener gets further away")
  void farShare(final double distance, final double heardAt, final double share) {
    assertEquals(share, GunNoise.farShare(distance, heardAt), 1.0E-9);
  }

  private static GunSounds sounds(
      final Optional<Identifier> shot,
      final Optional<Identifier> far,
      final Optional<Identifier> suppressed) {
    return new GunSounds(
        shot,
        far,
        suppressed,
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty());
  }

  @Test
  @DisplayName("an open shot plays its near sound and its far sound")
  void openShot() {
    final Identifier far = Identifier.of("test", "far");
    final GunSounds sounds = sounds(Optional.of(SHOT), Optional.of(far), Optional.empty());
    assertEquals(Optional.of(SHOT), GunNoise.nearShot(sounds, false));
    assertEquals(Optional.of(far), GunNoise.farShot(sounds, false));
  }

  @Test
  @DisplayName("a suppressed shot plays its suppressed sound and no far sound")
  void suppressedShot() {
    final Identifier quiet = Identifier.of("test", "quiet");
    final GunSounds sounds =
        sounds(Optional.of(SHOT), Optional.of(Identifier.of("test", "far")), Optional.of(quiet));
    assertEquals(Optional.of(quiet), GunNoise.nearShot(sounds, true));
    assertEquals(Optional.empty(), GunNoise.farShot(sounds, true));
  }

  @Test
  @DisplayName("a suppressed gun with no suppressed sound plays its usual shot")
  void suppressedFallsBack() {
    final GunSounds sounds = sounds(Optional.of(SHOT), Optional.empty(), Optional.empty());
    assertEquals(Optional.of(SHOT), GunNoise.nearShot(sounds, true));
  }
}
