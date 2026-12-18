package com.grahambartley.shared.gore.client.body;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.body.LimbCondition;
import java.util.function.Predicate;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

public final class LostLimbs {

  private LostLimbs() {}

  public static void hide(final BipedEntityModel<?> model, final BodyState body) {
    hideWhere(model, body, body::missing);
  }

  public static void hideNotWhole(final BipedEntityModel<?> model, final BodyState body) {
    hideWhere(model, body, part -> body.condition(part) != LimbCondition.WHOLE);
  }

  private static void hideWhere(
      final BipedEntityModel<?> model, final BodyState body, final Predicate<BodyPart> gone) {
    if (body.whole()) {
      return;
    }
    if (gone.test(BodyPart.HEAD)) {
      model.head.visible = false;
      model.hat.visible = false;
    }
    if (gone.test(BodyPart.RIGHT_ARM)) {
      model.rightArm.visible = false;
    }
    if (gone.test(BodyPart.LEFT_ARM)) {
      model.leftArm.visible = false;
    }
    if (gone.test(BodyPart.RIGHT_LEG)) {
      model.rightLeg.visible = false;
    }
    if (gone.test(BodyPart.LEFT_LEG)) {
      model.leftLeg.visible = false;
    }
    if (model instanceof PlayerEntityModel<?> player) {
      player.rightSleeve.visible &= player.rightArm.visible;
      player.leftSleeve.visible &= player.leftArm.visible;
      player.rightPants.visible &= player.rightLeg.visible;
      player.leftPants.visible &= player.leftLeg.visible;
    }
  }
}
