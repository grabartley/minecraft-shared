package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

class BodyPoserTest {

  private static final Vector3f LEAN = new Vector3f(0.3F, -0.2F, 0.1F);
  private static final Vector3f REACH = new Vector3f(1.4F, 0.5F, -0.3F);
  private static final Vector3f SHIFT = new Vector3f(1.0F, 2.0F, -3.0F);

  private final PlayerEntityModel<LivingEntity> model =
      new PlayerEntityModel<>(
          TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, false), 64, 64)
              .createModel(),
          false);

  @AfterEach
  void restore() {
    BodyPoser.restore();
  }

  @Test
  @DisplayName("an arm ends up where GeckoLib draws it on a rig with the same bones")
  void armMatchesRig() {
    final ClipPose pose =
        TestPoses.body(
            Map.of(
                "root", TestPoses.bone(LEAN, SHIFT, 1.0F),
                "body", TestPoses.bone(LEAN, SHIFT, 1.0F),
                "right_arm", TestPoses.bone(REACH, SHIFT, 1.0F)));
    final GeoBone root = rigBone(null, "root", 0.0F, 0.0F, LEAN);
    final GeoBone body = rigBone(root, "body", 0.0F, 12.0F, LEAN);
    final GeoBone arm = rigBone(body, "right_arm", 5.0F, 22.0F, REACH);
    final MatrixStack rig = new MatrixStack();
    List.of(root, body, arm).forEach(bone -> RenderUtil.prepMatrixForBone(rig, bone));

    final MatrixStack drawn = new MatrixStack();
    BodyPoser.moveRoot(drawn, pose, 1.0F);
    drawn.scale(-1.0F, -1.0F, 1.0F);
    drawn.translate(0.0F, -1.5F, 0.0F);
    BodyPoser.pose(model, pose, LyingLook.STANDING);
    model.rightArm.rotate(drawn);

    assertSamePlace(rig, new Vector3f(6, 12, -2), drawn, new Vector3f(-1, 10, -2));
    assertSamePlace(rig, new Vector3f(5, 22, 0), drawn, new Vector3f());
  }

  @Test
  @DisplayName("half of a clip leaves an arm halfway between the player's own pose and the clip's")
  void halfway() {
    model.rightArm.pitch = 0.4F;
    BodyPoser.pose(
        model,
        TestPoses.body(
            Map.of(
                "right_arm", TestPoses.bone(new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f(), 0.5F))),
        LyingLook.STANDING);
    assertEquals(-0.3F, model.rightArm.pitch, 1e-5F);
    assertEquals(model.rightArm.pitch, model.rightSleeve.pitch);
  }

  @Test
  @DisplayName("the head still looks where the player looks")
  void headLooks() {
    model.head.yaw = 0.6F;
    BodyPoser.pose(
        model, TestPoses.body(Map.of("right_arm", TestPoses.raised(45.0))), LyingLook.STANDING);
    assertEquals(0.6F, model.head.yaw, 1e-5F);
    assertEquals(0.6F, model.hat.yaw, 1e-5F);
  }

  @Test
  @DisplayName("arms that follow the look point along it, and the chest turns with them")
  void followsLook() {
    model.head.yaw = 0.6F;
    model.head.pitch = -0.4F;
    BodyPoser.pose(
        model,
        TestPoses.body(Map.of("right_arm", TestPoses.raised(90.0).following(1.0F))),
        LyingLook.STANDING);
    final MatrixStack arm = new MatrixStack();
    model.rightArm.rotate(arm);
    final MatrixStack head = new MatrixStack();
    model.head.rotate(head);
    final Vector3f pointing =
        arm.peek().getPositionMatrix().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
    final Vector3f looking =
        head.peek().getPositionMatrix().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
    assertTrue(pointing.equals(looking, 1e-5F), () -> pointing + " is not " + looking);
    assertEquals(0.6F, model.body.yaw, 1e-5F);
  }

  @ParameterizedTest(name = "in water {0}, pitch {1}, yaw {2}")
  @CsvSource({"false, 0, 0", "false, 30, 40", "false, -50, -35", "true, 25, 20", "true, -60, 0"})
  @DisplayName("arms that follow the look point along it when the player lies down")
  void lyingFollowsLook(final boolean inWater, final float pitch, final float yaw) {
    model.head.yaw = (float) Math.toRadians(yaw);
    model.head.pitch = (float) Math.toRadians(pitch);
    final MatrixStack standing = drawn(0.0F);
    model.head.rotate(standing);
    final Vector3f looking = direction(standing, new Vector3f(0.0F, 0.0F, -1.0F));

    model.head.pitch = (float) Math.toRadians(-45.0);
    BodyPoser.pose(
        model,
        TestPoses.body(Map.of("right_arm", TestPoses.raised(90.0).following(1.0F))),
        LyingLook.of(1.0F, inWater, pitch));
    final MatrixStack lying = drawn(inWater ? -90.0F - pitch : -90.0F);
    model.rightArm.rotate(lying);
    final Vector3f pointing = direction(lying, new Vector3f(0.0F, 1.0F, 0.0F));

    assertTrue(pointing.equals(looking, 1e-4F), () -> pointing + " is not " + looking);
    assertEquals(0.0F, model.body.yaw, 1e-5F);
  }

  @Test
  @DisplayName("an arm that does not follow the look lies as the clip has it")
  void lyingKeepsClip() {
    BodyPoser.pose(
        model,
        TestPoses.body(Map.of("right_arm", TestPoses.raised(30.0))),
        LyingLook.of(1.0F, false, 40.0F));
    assertEquals(Math.toRadians(-30.0), model.rightArm.pitch, 1e-5);
  }

  private static MatrixStack drawn(final float laidDegrees) {
    final MatrixStack matrices = new MatrixStack();
    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(laidDegrees));
    matrices.scale(-1.0F, -1.0F, 1.0F);
    return matrices;
  }

  private static Vector3f direction(final MatrixStack matrices, final Vector3f along) {
    return matrices.peek().getPositionMatrix().transformDirection(along);
  }

  @Test
  @DisplayName("the model goes back to how it was after the player is drawn")
  void restored() {
    model.rightLeg.pitch = 0.7F;
    final BonePose grown =
        new BonePose(
            BonePose.REST.rotation(),
            new Vector3f(3.0F, 3.0F, 3.0F),
            new Vector3f(2.0F, 2.0F, 2.0F),
            1.0F,
            1.0F,
            0.0F,
            0.0F);
    BodyPoser.pose(
        model, TestPoses.body(Map.of("right_leg", grown, "body", grown)), LyingLook.STANDING);
    assertEquals(2.0F, model.rightLeg.xScale);
    BodyPoser.restore();
    assertEquals(0.7F, model.rightLeg.pitch);
    assertEquals(1.0F, model.rightLeg.xScale);
    assertEquals(0.0F, model.body.pivotX);
    assertEquals(0.0F, model.jacket.pivotY);
  }

  private static GeoBone rigBone(
      final GeoBone parent, final String name, final float x, final float y, final Vector3f turn) {
    final GeoBone bone = new GeoBone(parent, name, false, 0.0, false, false);
    bone.updatePivot(x, y, 0.0F);
    bone.updateRotation(turn.x, turn.y, turn.z);
    bone.updatePosition(SHIFT.x, SHIFT.y, SHIFT.z);
    return bone;
  }

  private static void assertSamePlace(
      final MatrixStack rig, final Vector3f onRig, final MatrixStack drawn, final Vector3f onPart) {
    final Vector3f expected =
        rig.peek().getPositionMatrix().transformPosition(onRig.div(16.0F, new Vector3f()));
    final Vector3f actual =
        drawn.peek().getPositionMatrix().transformPosition(onPart.div(16.0F, new Vector3f()));
    assertTrue(actual.equals(expected, 1e-4F), () -> actual + " is not " + expected);
  }

  @Test
  @DisplayName("what a player wears on the back stays on the chest as it leans and turns")
  void backMovesWithChest() {
    model.head.yaw = 0.6F;
    final ClipPose pose =
        TestPoses.body(
            Map.of(
                "body", TestPoses.bone(LEAN, SHIFT, 1.0F),
                "right_arm", TestPoses.raised(90.0).following(1.0F)));
    final MatrixStack worn = new MatrixStack();
    BodyPoser.moveWithChest(worn, pose, LyingLook.STANDING, 0.6F);
    BodyPoser.pose(model, pose, LyingLook.STANDING);
    final MatrixStack chest = new MatrixStack();
    model.body.rotate(chest);
    assertSamePlace(chest, new Vector3f(3, 4, 2), worn, new Vector3f(3, 4, 2));
  }

  @Test
  @DisplayName("a head kept still by a clip only turns as the clip turns it")
  void headKeptStill() {
    model.head.yaw = 0.6F;
    model.head.pitch = -0.4F;
    BodyPoser.pose(
        model,
        TestPoses.body(Map.of("head", TestPoses.raised(30.0).ignoringLook(1.0F))),
        LyingLook.STANDING);
    assertEquals(0.0F, model.head.yaw, 1e-5F);
    assertEquals(Math.toRadians(-30.0), model.head.pitch, 1e-5);
  }
}
