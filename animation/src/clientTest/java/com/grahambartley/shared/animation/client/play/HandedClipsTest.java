package com.grahambartley.shared.animation.client.play;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import com.grahambartley.shared.animation.client.clip.ClipSource;
import com.grahambartley.shared.animation.client.pose.TestPoses;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Arm;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HandedClipsTest {

  private static final FakeClips AUTHORED = new FakeClips(true);
  private static final ClipPlay PLAY = FakeClips.once(FakeClips.RISE);
  private static final BonePose TILTED =
      TestPoses.bone(new Vector3f(0.3F, 0.4F, 0.0F), new Vector3f(1.0F, 2.0F, 3.0F), 1.0F);
  private static final ClipPose POSED =
      new ClipPose(
          Map.of("body", TILTED, "right_arm", TILTED, "left_arm", TestPoses.raised(10.0)),
          Map.of("item_right", TILTED));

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

  @Test
  @DisplayName("a clip plays as authored on the right arm")
  void rightHanded() {
    assertEquals(POSED, handed(PLAY.with(ClipHand.MAIN), Arm.RIGHT));
    assertEquals(POSED, handed(PLAY, Arm.LEFT));
  }

  @Test
  @DisplayName("a clip played on the left arm is a mirror image")
  void leftHanded() {
    final ClipPose held = handed(PLAY.with(ClipHand.MAIN), Arm.LEFT);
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
    final ClipPose held = handed(PLAY.with(ClipHand.ONLY_OFF), Arm.RIGHT);
    assertEquals(Set.of("left_arm"), held.body().keySet());
    assertEquals(Set.of("item_left"), held.view().keySet());
  }

  @Test
  @DisplayName("a clip that follows the look marks its bones")
  void look() {
    final ClipPose held = handed(PLAY.followingLook(), Arm.RIGHT);
    assertEquals(1.0F, held.bodyBone("right_arm").look());
  }

  @Test
  @DisplayName("a clip that keeps the head still says so even when it never moves the head")
  void stillHead() {
    assertEquals(0.0F, handed(PLAY, Arm.RIGHT).bodyBone("head").still());
    final ClipPose held = handed(PLAY.keepingHeadStill(), Arm.LEFT);
    assertEquals(1.0F, held.bodyBone("head").still());
  }

  private static ClipPose handed(final ClipPlay play, final Arm mainArm) {
    return new HandedClips(new Posed(POSED), mainArm).pose(play, 0.0F);
  }

  private record Posed(ClipPose shown) implements ClipSource {

    @Override
    public boolean has(final Clip clip) {
      return true;
    }

    @Override
    public float ticks(final Clip clip) {
      return FakeClips.LENGTH;
    }

    @Override
    public boolean loops(final Clip clip) {
      return false;
    }

    @Override
    public ClipPose pose(final ClipPlay play, final float ticks) {
      return shown;
    }
  }
}
