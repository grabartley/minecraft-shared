package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;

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
}
