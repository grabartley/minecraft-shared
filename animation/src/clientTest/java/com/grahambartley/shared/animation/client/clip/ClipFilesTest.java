package com.grahambartley.shared.animation.client.clip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animation.Animation;

class ClipFilesTest {

  private static final Animation BODY =
      TestClips.clip(
          Animation.LoopType.LOOP,
          TestClips.turned("body", 0.2, 0.0, 0.0),
          TestClips.turned("right_arm", 1.0, 0.0, 0.0));
  private static final Animation VIEW =
      TestClips.clip(Animation.LoopType.PLAY_ONCE, TestClips.turned("item_right", 0.5, 0.0, 0.0));

  @Test
  @DisplayName("a clip with its own first person part shows that in first person")
  void ownView() {
    final ClipPose pose = new ClipFiles.Loaded(BODY, Optional.of(VIEW)).at(0.0F, true);
    assertEquals(Set.of("body", "right_arm"), pose.body().keySet());
    assertEquals(Set.of("item_right"), pose.view().keySet());
  }

  @Test
  @DisplayName("a clip without one sways the hand after its arm")
  void swayedView() {
    assertEquals(
        Set.of("right_hand"),
        new ClipFiles.Loaded(BODY, Optional.empty()).at(0.0F, true).view().keySet());
  }

  @Test
  @DisplayName("a clip keeps the length and loop its file gives it")
  void length() {
    final ClipFiles.Loaded clip = new ClipFiles.Loaded(BODY, Optional.of(VIEW));
    assertEquals(20.0F, clip.ticks());
    assertTrue(clip.loops());
    assertFalse(new ClipFiles.Loaded(VIEW, Optional.empty()).loops());
  }

  @Test
  @DisplayName(
      "a clip told to keep the hands still sways nothing but keeps its own first person part")
  void stillHands() {
    assertEquals(
        Set.of(), new ClipFiles.Loaded(BODY, Optional.empty()).at(0.0F, false).view().keySet());
    assertEquals(
        Set.of("item_right"),
        new ClipFiles.Loaded(BODY, Optional.of(VIEW)).at(0.0F, false).view().keySet());
  }
}
