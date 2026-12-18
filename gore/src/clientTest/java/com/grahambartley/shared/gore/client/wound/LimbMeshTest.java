package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.client.body.TestModels;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.entity.mob.ZombieEntity;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LimbMeshTest {

  private static final float CLOSE = 1.0e-5F;
  private static final float TEXTURE = 64.0F;
  private static final float PIXEL = 16.0F;

  private static void assertVector(final Vector3f expected, final Vector3f actual) {
    assertEquals(expected.x(), actual.x(), CLOSE, "x");
    assertEquals(expected.y(), actual.y(), CLOSE, "y");
    assertEquals(expected.z(), actual.z(), CLOSE, "z");
  }

  private static float facing(final LimbMesh.Face face) {
    final List<LimbMesh.Corner> corners = face.corners();
    final Vector3f origin = corners.getFirst().pos();
    final Vector3f across = new Vector3f(corners.get(1).pos()).sub(origin);
    final Vector3f along = new Vector3f(corners.get(2).pos()).sub(origin);
    return Math.signum(across.cross(along).dot(face.normal()));
  }

  private static LimbMesh zombieRightArm() {
    return LimbMesh.atRest(List.of(TestModels.zombie().rightArm));
  }

  @Test
  @DisplayName("a zombie arm at rest has the six faces and the size vanilla gives it")
  void atRest() {
    final LimbMesh arm = zombieRightArm();
    assertEquals(6, arm.faces().size());
    assertVector(new Vector3f(-8.0F, 0.0F, -2.0F).div(PIXEL), arm.bounds().min());
    assertVector(new Vector3f(-4.0F, 12.0F, 2.0F).div(PIXEL), arm.bounds().max());
  }

  @Test
  @DisplayName("reading a limb at rest ignores its pose and leaves the pose as it was")
  void keepsPose() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    final ModelPart arm = zombie.rightArm;
    arm.pitch = 1.2F;
    arm.pivotY = 5.0F;
    arm.visible = false;
    final LimbMesh mesh = LimbMesh.atRest(List.of(arm));
    assertVector(zombieRightArm().bounds().max(), mesh.bounds().max());
    assertEquals(1.2F, arm.pitch);
    assertEquals(5.0F, arm.pivotY);
    assertEquals(false, arm.visible);
  }

  @Test
  @DisplayName(
      "a stump keeps the top three pixels of the limb, with the texture cut at the same row")
  void stump() {
    final LimbMesh stump = zombieRightArm().stump();
    assertEquals(5, stump.faces().size());
    assertEquals(3.0F / PIXEL, stump.bounds().max().y(), CLOSE);
    assertEquals(0.0F, stump.bounds().min().y(), CLOSE);
    final float sideTop = 20.0F;
    int cutCorners = 0;
    for (final LimbMesh.Face face : stump.faces()) {
      for (final LimbMesh.Corner corner : face.corners()) {
        if (Math.abs(corner.pos().y() - 3.0F / PIXEL) < CLOSE) {
          assertEquals((sideTop + 3.0F) / TEXTURE, corner.v(), CLOSE);
          cutCorners++;
        }
      }
    }
    final int sides = 4;
    assertEquals(sides * 2, cutCorners);
  }

  @Test
  @DisplayName(
      "moving a limb into rig space turns it half round the z axis and keeps faces outward")
  void toRig() {
    final LimbMesh arm = zombieRightArm();
    final LimbMesh rig = arm.toRig();
    assertVector(
        new Vector3f(4.0F / PIXEL, VanillaRigSpace.MODEL_DROP - 12.0F / PIXEL, -2.0F / PIXEL),
        rig.bounds().min());
    assertVector(
        new Vector3f(8.0F / PIXEL, VanillaRigSpace.MODEL_DROP, 2.0F / PIXEL), rig.bounds().max());
    for (int i = 0; i < arm.faces().size(); i++) {
      final LimbMesh.Face from = arm.faces().get(i);
      final LimbMesh.Face to = rig.faces().get(i);
      assertVector(
          new Vector3f(-from.normal().x(), -from.normal().y(), from.normal().z()), to.normal());
      assertEquals(facing(from), facing(to), "face " + i);
      assertTrue(facing(to) != 0.0F);
    }
  }

  @Test
  @DisplayName("an empty mesh has empty bounds")
  void empty() {
    assertEquals(LimbMesh.Bounds.EMPTY, new LimbMesh(List.of()).bounds());
  }
}
