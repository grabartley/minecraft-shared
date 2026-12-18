package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LostLimbsTest {

  private static PlayerEntityModel<LivingEntity> player() {
    final ModelPart root =
        TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, false), 64, 64)
            .createModel();
    return new PlayerEntityModel<>(root, false);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(BodyPart.class)
  @DisplayName("a lost part hides its piece of the plain player model and nothing else")
  void hidesPlayerModel(final BodyPart lost) {
    final PlayerEntityModel<LivingEntity> model = player();
    model.setVisible(true);
    LostLimbs.hide(model, BodyState.WHOLE.cut(lost, 0L, 0));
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
    final PlayerEntityModel<LivingEntity> hidden = player();
    hidden.setVisible(true);
    LostLimbs.hideNotWhole(hidden, BodyState.WHOLE.fit(part, 0L));
    assertEquals(part != BodyPart.RIGHT_ARM, hidden.rightArm.visible, "right arm");
    assertEquals(part != BodyPart.LEFT_ARM, hidden.leftArm.visible, "left arm");
    assertEquals(part != BodyPart.RIGHT_LEG, hidden.rightLeg.visible, "right leg");
    assertEquals(part != BodyPart.LEFT_LEG, hidden.leftLeg.visible, "left leg");
    final PlayerEntityModel<LivingEntity> armour = player();
    armour.setVisible(true);
    LostLimbs.hide(armour, BodyState.WHOLE.fit(part, 0L));
    assertTrue(armour.rightArm.visible && armour.leftArm.visible);
    assertTrue(armour.rightLeg.visible && armour.leftLeg.visible);
  }
}
