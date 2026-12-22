package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.ClipPose;
import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HandedClipsTest {

  private static final FakeClips AUTHORED = new FakeClips(true);

  @Test
  @DisplayName("a clip keeps its authored length and looping in either hand")
  void timing() {
    final HandedClips clips = new HandedClips(AUTHORED, Arm.LEFT);
    assertEquals(FakeClips.LENGTH, clips.ticks(FakeClips.RISE));
    assertTrue(clips.loops(FakeClips.RISE));
  }

  @Test
  @DisplayName("a clip played with one hand poses only that arm")
  void posesOneArm() {
    final ClipPlay play = FakeClips.held(FakeClips.RISE).with(ClipHand.ONLY_MAIN);
    assertEquals(ClipPose.REST, new HandedClips(AUTHORED, Arm.RIGHT).pose(play, 0.0F));
  }

  @Test
  @DisplayName("a clip with no file poses nothing, whatever it was asked to do")
  void missing() {
    final ClipPlay play = FakeClips.held(FakeClips.MISSING).keepingHeadStill();
    assertEquals(ClipPose.REST, new HandedClips(AUTHORED, Arm.RIGHT).pose(play, 0.0F));
  }
}
