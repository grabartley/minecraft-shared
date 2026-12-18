package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LostLimbsTest {

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("a lost part hides its piece of the plain player model and nothing else")
  void hidesPlayerModel(final BodyPart lost) {
    final PlayerEntityModel<LivingEntity> model = TestModels.player();
    model.setVisible(true);
    LostLimbs.hide(HumanoidParts.biped(model), BodyState.WHOLE.cut(lost, 0L, 0), new PartChanges());
    assertEquals(lost != BodyPart.HEAD, model.head.visible, "head");
    assertEquals(lost != BodyPart.HEAD, model.hat.visible, "hat");
    assertEquals(lost != BodyPart.RIGHT_ARM, model.rightArm.visible, "right arm");
    assertEquals(lost != BodyPart.RIGHT_ARM, model.rightSleeve.visible, "right sleeve");
    assertEquals(lost != BodyPart.LEFT_ARM, model.leftArm.visible, "left arm");
    assertEquals(lost != BodyPart.LEFT_ARM, model.leftSleeve.visible, "left sleeve");
    assertEquals(lost != BodyPart.RIGHT_LEG, model.rightLeg.visible, "right leg");
    assertEquals(lost != BodyPart.RIGHT_LEG, model.rightPants.visible, "right pants");
    assertEquals(lost != BodyPart.LEFT_LEG, model.leftLeg.visible, "left leg");
    assertEquals(lost != BodyPart.LEFT_LEG, model.leftPants.visible, "left pants");
    assertTrue(model.body.visible);
    assertTrue(model.jacket.visible);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("a replaced limb hides the flesh limb only where the replacement is drawn instead")
  void replacedHidesOnlyThePlayerLimb(final BodyPart part) {
    final PlayerEntityModel<LivingEntity> hidden = TestModels.player();
    hidden.setVisible(true);
    final PartChanges changes = new PartChanges();
    LostLimbs.hideNotWhole(HumanoidParts.biped(hidden), BodyState.WHOLE.fit(part, 0L), changes);
    assertEquals(part != BodyPart.RIGHT_ARM, hidden.rightArm.visible, "right arm");
    assertEquals(part != BodyPart.LEFT_ARM, hidden.leftArm.visible, "left arm");
    assertEquals(part != BodyPart.RIGHT_LEG, hidden.rightLeg.visible, "right leg");
    assertEquals(part != BodyPart.LEFT_LEG, hidden.leftLeg.visible, "left leg");
    final PlayerEntityModel<LivingEntity> armour = TestModels.player();
    armour.setVisible(true);
    LostLimbs.hide(HumanoidParts.biped(armour), BodyState.WHOLE.fit(part, 0L), new PartChanges());
    assertTrue(armour.rightArm.visible && armour.leftArm.visible);
    assertTrue(armour.rightLeg.visible && armour.leftLeg.visible);
    changes.restore();
    assertTrue(hidden.rightArm.visible && hidden.leftArm.visible);
    assertTrue(hidden.rightLeg.visible && hidden.leftLeg.visible);
  }

  @Test
  @DisplayName("the changes made to hide a lost part are all undone by restore")
  void restoresMob() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    final PartChanges changes = new PartChanges();
    LostLimbs.hide(
        HumanoidParts.biped(zombie),
        BodyState.WHOLE.cut(BodyPart.HEAD, 0L, 0).cut(BodyPart.LEFT_LEG, 0L, 0),
        changes);
    assertFalse(zombie.head.visible || zombie.hat.visible || zombie.leftLeg.visible);
    changes.restore();
    assertTrue(zombie.head.visible && zombie.hat.visible && zombie.leftLeg.visible);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM"})
  @DisplayName("an illager with crossed arms that loses one shows the other arm on its own")
  void uncrossesArms(final BodyPart lost) {
    final ModelPart root = TestModels.illager().getPart();
    final ModelPart crossed = root.getChild(EntityModelPartNames.ARMS);
    final ModelPart right = root.getChild(EntityModelPartNames.RIGHT_ARM);
    final ModelPart left = root.getChild(EntityModelPartNames.LEFT_ARM);
    crossed.visible = true;
    right.visible = false;
    left.visible = false;
    final PartChanges changes = new PartChanges();
    LostLimbs.hide(HumanoidParts.illager(root), BodyState.WHOLE.cut(lost, 0L, 0), changes);
    assertFalse(crossed.visible, "crossed arms");
    assertEquals(lost != BodyPart.RIGHT_ARM, right.visible, "right arm");
    assertEquals(lost != BodyPart.LEFT_ARM, left.visible, "left arm");
    changes.restore();
    assertTrue(crossed.visible);
    assertFalse(right.visible || left.visible);
  }

  @Test
  @DisplayName("an illager with its arms apart only hides the lost arm")
  void armsApart() {
    final ModelPart root = TestModels.illager().getPart();
    final ModelPart crossed = root.getChild(EntityModelPartNames.ARMS);
    crossed.visible = false;
    LostLimbs.hide(
        HumanoidParts.illager(root),
        BodyState.WHOLE.cut(BodyPart.LEFT_ARM, 0L, 0),
        new PartChanges());
    assertFalse(crossed.visible);
    assertTrue(root.getChild(EntityModelPartNames.RIGHT_ARM).visible);
    assertFalse(root.getChild(EntityModelPartNames.LEFT_ARM).visible);
  }

  @Test
  @DisplayName("an illager that loses a leg keeps its arms crossed")
  void keepsCrossedArms() {
    final ModelPart root = TestModels.illager().getPart();
    final ModelPart crossed = root.getChild(EntityModelPartNames.ARMS);
    crossed.visible = true;
    LostLimbs.hide(
        HumanoidParts.illager(root),
        BodyState.WHOLE.cut(BodyPart.RIGHT_LEG, 0L, 0),
        new PartChanges());
    assertTrue(crossed.visible);
    assertFalse(root.getChild(EntityModelPartNames.RIGHT_LEG).visible);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM"})
  @DisplayName("a villager that loses an arm uncrosses its arms and shows the other on its own")
  void villagerUncrossesArms(final BodyPart lost) {
    final ModelPart root = TestModels.villager().getPart();
    final ModelPart crossed = root.getChild(EntityModelPartNames.ARMS);
    final ModelPart right = root.getChild(VillagerArms.RIGHT);
    final ModelPart left = root.getChild(VillagerArms.LEFT);
    final PartChanges changes = new PartChanges();
    LostLimbs.hide(HumanoidParts.villager(root), BodyState.WHOLE.cut(lost, 0L, 0), changes);
    assertFalse(crossed.visible, "crossed arms");
    assertEquals(lost != BodyPart.RIGHT_ARM, right.visible, "right arm");
    assertEquals(lost != BodyPart.LEFT_ARM, left.visible, "left arm");
    changes.restore();
    assertTrue(crossed.visible);
    assertFalse(right.visible || left.visible);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"HEAD", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("a villager that loses its head or a leg hides that part and keeps its arms crossed")
  void villagerKeepsCrossedArms(final BodyPart lost) {
    final ModelPart root = TestModels.villager().getPart();
    LostLimbs.hide(
        HumanoidParts.villager(root), BodyState.WHOLE.cut(lost, 0L, 0), new PartChanges());
    assertEquals(lost != BodyPart.HEAD, root.getChild(EntityModelPartNames.HEAD).visible);
    assertEquals(lost != BodyPart.RIGHT_LEG, root.getChild(EntityModelPartNames.RIGHT_LEG).visible);
    assertEquals(lost != BodyPart.LEFT_LEG, root.getChild(EntityModelPartNames.LEFT_LEG).visible);
    assertTrue(root.getChild(EntityModelPartNames.ARMS).visible);
    assertFalse(root.getChild(VillagerArms.RIGHT).visible);
    assertFalse(root.getChild(VillagerArms.LEFT).visible);
  }
}
