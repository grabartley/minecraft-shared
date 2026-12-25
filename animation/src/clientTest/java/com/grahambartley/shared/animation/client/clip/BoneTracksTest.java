package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import java.util.List;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.keyframe.KeyframeStack;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.loading.math.MathValue;

class BoneTracksTest {

  @Test
  @DisplayName("a bone's angles come back out of its pose")
  void angles() {
    final BonePose pose = BoneTracks.at(TestClips.turned("head", 0.3, -0.5, 0.7), 0.0);
    assertTrue(pose.angles().equals(new Vector3f(0.3F, -0.5F, 0.7F), 1e-5F));
    assertEquals(1.0F, pose.turned());
    assertEquals(0.0F, pose.moved());
  }

  @Test
  @DisplayName("a bone that only moves leaves its turn to the player")
  void onlyMoves() {
    final BonePose pose =
        BoneTracks.at(
            new BoneAnimation(
                "head", TestClips.NONE, TestClips.still(1.0, 2.0, 3.0), TestClips.NONE),
            0.0);
    assertEquals(0.0F, pose.turned());
    assertEquals(1.0F, pose.moved());
    assertEquals(new Vector3f(1.0F, 2.0F, 3.0F), pose.position());
    assertEquals(new Vector3f(1.0F, 1.0F, 1.0F), pose.scale());
  }

  @Test
  @DisplayName("a bone that only grows still counts as moved")
  void onlyScales() {
    final BonePose pose =
        BoneTracks.at(
            new BoneAnimation(
                "head", TestClips.NONE, TestClips.NONE, TestClips.still(2.0, 2.0, 2.0)),
            0.0);
    assertEquals(1.0F, pose.moved());
    assertEquals(new Vector3f(), pose.position());
    assertEquals(new Vector3f(2.0F, 2.0F, 2.0F), pose.scale());
  }

  @ParameterizedTest
  @CsvSource({"0, 1", "5, 2", "10, 3", "12.5, 1.5", "15, 0", "400, 0"})
  @DisplayName("a track moves between its keyframes and rests on the last one")
  void sampled(final double ticks, final float value) {
    final List<Keyframe<MathValue>> riseAndFall =
        List.of(
            TestClips.key(0.0, 1.0, 1.0),
            TestClips.key(10.0, 1.0, 3.0),
            TestClips.key(5.0, 3.0, 0.0));
    final BoneAnimation bone =
        new BoneAnimation(
            "body",
            TestClips.NONE,
            new KeyframeStack<>(riseAndFall, riseAndFall, riseAndFall),
            TestClips.NONE);
    assertTrue(BoneTracks.at(bone, ticks).position().equals(new Vector3f(value), 1e-5F));
  }

  @Test
  @DisplayName("a turn written as a formula is in degrees, flipped on the axes GeckoLib flips")
  void formula() {
    final MathValue ninety = MathParser.compileExpression("math.abs(-90)");
    final List<Keyframe<MathValue>> keys = List.of(new Keyframe<>(0.0, ninety, ninety));
    final BoneAnimation bone =
        new BoneAnimation(
            "body", new KeyframeStack<>(keys, keys, keys), TestClips.NONE, TestClips.NONE);
    final float quarter = (float) (Math.PI / 2);
    assertTrue(
        BoneTracks.angles(bone, 0.0).equals(new Vector3f(-quarter, -quarter, quarter), 1e-5F));
  }
}
