package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.loading.math.MathValue;

class ClipTrackTest {

  private static final List<Keyframe<MathValue>> RISE_AND_FALL =
      List.of(
          TestClips.key(0.0, 1.0, 1.0),
          TestClips.key(10.0, 1.0, 3.0),
          TestClips.key(5.0, 3.0, 0.0));

  @ParameterizedTest
  @CsvSource({"0, 1", "5, 2", "10, 3", "12.5, 1.5", "15, 0", "400, 0"})
  @DisplayName("a track moves between its keyframes and rests on the last one")
  void sampled(final double ticks, final float value) {
    assertEquals(value, ClipTrack.at(RISE_AND_FALL, ticks, ClipTrack.PLAIN, 9.0F), 1e-5F);
  }

  @Test
  @DisplayName("a track with no keyframes gives the value for a missing one")
  void missing() {
    assertEquals(9.0F, ClipTrack.at(List.of(), 3.0, ClipTrack.PLAIN, 9.0F));
  }

  @Test
  @DisplayName("a turn written as a formula is in degrees, flipped on the axes GeckoLib flips")
  void formula() {
    final MathValue ninety = MathParser.compileExpression("math.abs(-90)");
    final List<Keyframe<MathValue>> keys = List.of(new Keyframe<>(0.0, ninety, ninety));
    assertEquals(Math.PI / 2, ClipTrack.at(keys, 0.0, ClipTrack.TURN, 0.0F), 1e-5);
    assertEquals(-Math.PI / 2, ClipTrack.at(keys, 0.0, ClipTrack.TURN_BACK, 0.0F), 1e-5);
  }
}
