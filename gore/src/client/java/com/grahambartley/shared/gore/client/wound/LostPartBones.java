package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.body.BodyState;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;

public final class LostPartBones {

  private LostPartBones() {}

  public static List<GeoBone> hide(
      final BodyState body,
      @Nullable final GeoBone head,
      @Nullable final GeoBone rightArm,
      @Nullable final GeoBone leftArm,
      @Nullable final GeoBone rightLeg,
      @Nullable final GeoBone leftLeg,
      @Nullable final GeoBone rightBoot,
      @Nullable final GeoBone leftBoot) {
    final List<GeoBone> hidden = new ArrayList<>();
    if (body.whole()) {
      return hidden;
    }
    hideIf(hidden, body.missing(BodyPart.HEAD), head);
    hideIf(hidden, body.missing(BodyPart.RIGHT_ARM), rightArm);
    hideIf(hidden, body.missing(BodyPart.LEFT_ARM), leftArm);
    hideIf(hidden, body.missing(BodyPart.RIGHT_LEG), rightLeg, rightBoot);
    hideIf(hidden, body.missing(BodyPart.LEFT_LEG), leftLeg, leftBoot);
    return hidden;
  }

  public static void show(final List<GeoBone> hidden) {
    hidden.forEach(bone -> bone.setHidden(false));
    hidden.clear();
  }

  private static void hideIf(
      final List<GeoBone> hidden, final boolean lost, final GeoBone... bones) {
    if (!lost) {
      return;
    }
    for (final GeoBone bone : bones) {
      if (bone != null && !bone.isHidden()) {
        bone.setHidden(true);
        hidden.add(bone);
      }
    }
  }
}
