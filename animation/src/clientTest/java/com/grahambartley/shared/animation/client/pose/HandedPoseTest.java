package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HandedPoseTest {

  private static final ClipPlay PLAY =
      ClipPlay.once(new Clip(Identifier.of("test", "player"), "wave"), ClipChannel.ACTION);
  private static final BonePose TILTED =
      TestPoses.bone(new Vector3f(0.3F, 0.4F, 0.0F), new Vector3f(1.0F, 2.0F, 3.0F), 1.0F);
  private static final ClipPose AUTHORED =
      new ClipPose(
          Map.of("body", TILTED, "right_arm", TILTED, "left_arm", TestPoses.raised(10.0)),
          Map.of("item_right", TILTED));

  @Test
  @DisplayName("a clip plays as authored on the right arm")
  void rightHanded() {
    assertEquals(AUTHORED, HandedPose.of(AUTHORED, PLAY.with(ClipHand.MAIN), Arm.RIGHT));
    assertEquals(AUTHORED, HandedPose.of(AUTHORED, PLAY, Arm.LEFT));
  }

  @Test
  @DisplayName("a clip played on the left arm is a mirror image")
  void leftHanded() {
    final ClipPose held = HandedPose.of(AUTHORED, PLAY.with(ClipHand.MAIN), Arm.LEFT);
    assertEquals(Set.of("item_left"), held.view().keySet());
    final BonePose arm = held.bodyBone("left_arm");
    assertEquals(new Vector3f(-1.0F, 2.0F, 3.0F), arm.position());
    final Vector3f point = arm.rotation().transform(new Vector3f(-1.0F, 5.0F, 7.0F));
    final Vector3f mirror = TILTED.rotation().transform(new Vector3f(1.0F, 5.0F, 7.0F));
    assertTrue(point.equals(new Vector3f(-mirror.x, mirror.y, mirror.z), 1e-5F));
  }

  @Test
  @DisplayName("a clip for one arm leaves the rest of the body alone")
  void oneArm() {
    final ClipPose held = HandedPose.of(AUTHORED, PLAY.with(ClipHand.ONLY_OFF), Arm.RIGHT);
    assertEquals(Set.of("left_arm"), held.body().keySet());
    assertEquals(Set.of("item_left"), held.view().keySet());
  }

  @Test
  @DisplayName("a clip that follows the look marks its bones")
  void look() {
    final ClipPose held = HandedPose.of(AUTHORED, PLAY.followingLook(), Arm.RIGHT);
    assertEquals(1.0F, held.bodyBone("right_arm").look());
  }

  @Test
  @DisplayName("a clip that keeps the head still says so even when it never moves the head")
  void stillHead() {
    assertEquals(0.0F, HandedPose.of(AUTHORED, PLAY, Arm.RIGHT).bodyBone("head").still());
    final ClipPose held = HandedPose.of(AUTHORED, PLAY.keepingHeadStill(), Arm.LEFT);
    assertEquals(1.0F, held.bodyBone("head").still());
  }
}
