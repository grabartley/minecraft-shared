package com.grahambartley.shared.gore.client.body;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.body.LimbCondition;
import java.util.function.Predicate;
import net.minecraft.client.render.entity.model.BipedEntityModel;

public final class LostLimbs {

  private LostLimbs() {}

  public static void hide(final BipedEntityModel<?> model, final BodyState body) {
    hide(HumanoidParts.biped(model), body, new PartChanges());
  }

  public static void hideNotWhole(final BipedEntityModel<?> model, final BodyState body) {
    hideWhere(
        HumanoidParts.biped(model),
        body,
        part -> body.condition(part) != LimbCondition.WHOLE,
        new PartChanges());
  }

  public static void hide(
      final HumanoidParts parts, final BodyState body, final PartChanges changes) {
    hideWhere(parts, body, body::missing, changes);
  }

  private static void hideWhere(
      final HumanoidParts parts,
      final BodyState body,
      final Predicate<BodyPart> gone,
      final PartChanges changes) {
    if (body.whole()) {
      return;
    }
    for (final BodyPart part : BodyPart.values()) {
      if (gone.test(part)) {
        changes.show(parts.limb(part), false);
        parts.layers(part).forEach(layer -> changes.show(layer, false));
      }
    }
    parts
        .crossedArms()
        .filter(
            arms -> arms.visible && (gone.test(BodyPart.RIGHT_ARM) || gone.test(BodyPart.LEFT_ARM)))
        .ifPresent(
            arms -> {
              changes.show(arms, false);
              for (final BodyPart arm : new BodyPart[] {BodyPart.RIGHT_ARM, BodyPart.LEFT_ARM}) {
                if (!gone.test(arm)) {
                  changes.show(parts.limb(arm), true);
                }
              }
            });
  }
}
