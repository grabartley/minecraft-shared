package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.wound.LimbMesh;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.IllagerEntityModel;
import net.minecraft.util.math.MathHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VillagerArmsTest {

  private static final float CLOSE = 1.0e-5F;

  @Test
  @DisplayName("each arm hangs from the same shoulder and has the same size as an illager's arm")
  void sameAsIllager() {
    final ModelPart villager = TestModels.villager().getPart();
    final ModelPart illager = IllagerEntityModel.getTexturedModelData().createModel();
    assertSameShape(
        illager.getChild(EntityModelPartNames.RIGHT_ARM), villager.getChild(VillagerArms.RIGHT));
    assertSameShape(
        illager.getChild(EntityModelPartNames.LEFT_ARM), villager.getChild(VillagerArms.LEFT));
  }

  @Test
  @DisplayName("the arms apart are hidden at rest and the crossed arms stay")
  void hiddenAtRest() {
    final ModelPart root = TestModels.villager().getPart();
    assertFalse(root.getChild(VillagerArms.RIGHT).visible);
    assertFalse(root.getChild(VillagerArms.LEFT).visible);
    assertTrue(root.getChild(EntityModelPartNames.ARMS).visible);
  }

  @Test
  @DisplayName("a model built without the arms apart is left alone")
  void absent() {
    final ModelPart root = TestModels.villagerWithoutArmsApart().getPart();
    assertFalse(VillagerArms.present(root));
    VillagerArms.rest(root);
    VillagerArms.pose(root, 1.0F, 1.0F);
    assertFalse(root.hasChild(VillagerArms.RIGHT));
  }

  @Test
  @DisplayName("standing still, both arms hang straight down")
  void still() {
    assertEquals(0.0F, VillagerArms.pitch(BodyPart.RIGHT_ARM, 3.0F, 0.0F), CLOSE);
    assertEquals(0.0F, VillagerArms.pitch(BodyPart.LEFT_ARM, 3.0F, 0.0F), CLOSE);
  }

  @Test
  @DisplayName("walking swings the arms in turn, a full stride either way")
  void walking() {
    assertEquals(-1.0F, VillagerArms.pitch(BodyPart.RIGHT_ARM, 0.0F, 1.0F), CLOSE);
    assertEquals(1.0F, VillagerArms.pitch(BodyPart.LEFT_ARM, 0.0F, 1.0F), CLOSE);
    final float halfStride = MathHelper.PI / VillagerArms.SWING_RATE;
    assertEquals(0.5F, VillagerArms.pitch(BodyPart.RIGHT_ARM, halfStride, 0.5F), CLOSE);
    assertEquals(-0.5F, VillagerArms.pitch(BodyPart.LEFT_ARM, halfStride, 0.5F), CLOSE);
  }

  @Test
  @DisplayName("pose swings the arms apart and keeps them facing forward")
  void pose() {
    final ModelPart root = TestModels.villager().getPart();
    final ModelPart right = root.getChild(VillagerArms.RIGHT);
    right.yaw = 1.0F;
    right.roll = 1.0F;
    VillagerArms.pose(root, 0.0F, 1.0F);
    assertEquals(-1.0F, right.pitch, CLOSE);
    assertEquals(0.0F, right.yaw, CLOSE);
    assertEquals(0.0F, right.roll, CLOSE);
    assertEquals(1.0F, root.getChild(VillagerArms.LEFT).pitch, CLOSE);
  }

  private static void assertSameShape(final ModelPart expected, final ModelPart actual) {
    assertEquals(expected.getDefaultTransform().pivotX, actual.getDefaultTransform().pivotX);
    assertEquals(expected.getDefaultTransform().pivotY, actual.getDefaultTransform().pivotY);
    assertEquals(expected.getDefaultTransform().pivotZ, actual.getDefaultTransform().pivotZ);
    final LimbMesh.Bounds want = LimbMesh.atRest(List.of(expected)).bounds();
    final LimbMesh.Bounds got = LimbMesh.atRest(List.of(actual)).bounds();
    assertEquals(want.min().x(), got.min().x(), CLOSE);
    assertEquals(want.min().y(), got.min().y(), CLOSE);
    assertEquals(want.min().z(), got.min().z(), CLOSE);
    assertEquals(want.max().x(), got.max().x(), CLOSE);
    assertEquals(want.max().y(), got.max().y(), CLOSE);
    assertEquals(want.max().z(), got.max().z(), CLOSE);
  }
}
