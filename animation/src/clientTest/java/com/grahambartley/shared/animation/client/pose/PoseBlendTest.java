package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PoseBlendTest {

  @Test
  @DisplayName("a bone leaving rest takes its own turn at a growing weight")
  void fromRest() {
    final BonePose half = PoseBlend.between(BonePose.REST, TestPoses.raised(80.0), 0.5F);
    assertEquals(80.0, TestPoses.raise(half), 1e-3);
    assertEquals(0.5F, half.turned());
    assertEquals(0.5F, half.moved());
  }

  @Test
  @DisplayName("a bone going from one clip to the next turns evenly between them")
  void betweenClips() {
    final BonePose quarter =
        PoseBlend.between(TestPoses.raised(20.0), TestPoses.raised(60.0), 0.25F);
    assertEquals(30.0, TestPoses.raise(quarter), 1e-3);
    assertEquals(1.0F, quarter.turned());
  }

  @Test
  @DisplayName("blending starts at one pose and ends at the other")
  void ends() {
    final ClipPose from = TestPoses.body(Map.of("head", TestPoses.raised(20.0)));
    final ClipPose to = TestPoses.view(Map.of("right_arm", TestPoses.raised(20.0)));
    assertSame(from, PoseBlend.between(from, to, 0.0F));
    assertSame(to, PoseBlend.between(from, to, 1.0F));
    final ClipPose half = PoseBlend.between(from, to, 0.5F);
    assertEquals(Set.of("head"), half.body().keySet());
    assertEquals(Set.of("right_arm"), half.view().keySet());
  }

  @Test
  @DisplayName("a clip on top hides what is below as it comes in")
  void over() {
    final BonePose lower = TestPoses.raised(20.0);
    final BonePose upper =
        TestPoses.bone(
            new Vector3f((float) Math.toRadians(60.0), 0.0F, 0.0F), new Vector3f(8, 0, 0), 0.5F);
    final BonePose shown = PoseBlend.over(lower, upper);
    assertEquals(40.0, TestPoses.raise(shown), 1e-3);
    assertEquals(4.0F, shown.position().x(), 1e-5F);
    assertEquals(1.0F, shown.turned());
  }

  @Test
  @DisplayName("a clip on top that leaves a bone alone leaves it to the clip below")
  void overOtherBones() {
    final BonePose lower = TestPoses.raised(20.0);
    assertEquals(20.0, TestPoses.raise(PoseBlend.over(lower, BonePose.REST)), 1e-3);
  }

  @Test
  @DisplayName("how far a bone follows the look blends with its turn")
  void look() {
    final BonePose following = TestPoses.raised(90.0).following(1.0F);
    assertEquals(0.5F, PoseBlend.between(following, TestPoses.raised(10.0), 0.5F).look(), 1e-5F);
    assertEquals(1.0F, PoseBlend.between(BonePose.REST, following, 0.5F).look(), 1e-5F);
  }

  @Test
  @DisplayName("a head kept still lets go of the look evenly, and a clip on top does not free it")
  void still() {
    final BonePose still = BonePose.REST.ignoringLook(1.0F);
    assertEquals(0.25F, PoseBlend.between(BonePose.REST, still, 0.25F).still());
    assertEquals(0.75F, PoseBlend.between(still, BonePose.REST, 0.25F).still());
    assertEquals(1.0F, PoseBlend.over(still, TestPoses.raised(20.0)).still());
  }
}
