package com.grahambartley.shared.gore.limb;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.Hobble;
import java.util.Optional;
import net.minecraft.entity.EntityPose;
import net.minecraft.util.Arm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HobbleRulesTest {

  private static Optional<Hobble> hobble(final BodyPart leg, final Hobble.Motion motion) {
    return leg == null ? Optional.empty() : Optional.of(new Hobble(leg, motion));
  }

  @ParameterizedTest(name = "one leg {0}, left leg {1}, upright {2}, swing {3}, hurt {4}: {5} {6}")
  @CsvSource({
    "false, true, true, 0.0, false, , ",
    "false, true, true, 0.9, true, , ",
    "true, true, false, 0.0, false, , ",
    "true, false, false, 0.9, true, , ",
    "true, true, true, 0.0, false, LEFT_LEG, IDLE",
    "true, true, true, 0.05, false, LEFT_LEG, IDLE",
    "true, true, true, 0.3, false, LEFT_LEG, WALK",
    "true, true, true, 0.9, false, LEFT_LEG, WALK",
    "true, true, true, 0.3, true, LEFT_LEG, HURT",
    "true, false, true, 0.0, false, RIGHT_LEG, IDLE",
    "true, false, true, 0.3, false, RIGHT_LEG, WALK",
    "true, false, true, 0.0, true, RIGHT_LEG, HURT"
  })
  @DisplayName(
      "a body on one leg that stands upright hobbles on the leg it has left, flinches when hurt,"
          + " and otherwise hops or stands still")
  void picks(
      final boolean oneLeg,
      final boolean leftLeg,
      final boolean upright,
      final float limbSwing,
      final boolean hurt,
      final BodyPart leg,
      final Hobble.Motion motion) {
    assertEquals(
        hobble(leg, motion),
        HobbleRules.of(new HobbleRules.Cue(oneLeg, leftLeg, upright, limbSwing, hurt)));
  }

  @ParameterizedTest(
      name =
          "lost {0} and {1}, natural {2}, aloft {3}, pose {4}, riding {5}, hurt time {6}: {7} {8}")
  @CsvSource({
    ", , RIGHT, false, STANDING, false, 0, , ",
    "RIGHT_LEG, , RIGHT, false, STANDING, false, 0, LEFT_LEG, IDLE",
    "LEFT_LEG, , LEFT, false, STANDING, false, 0, RIGHT_LEG, IDLE",
    "RIGHT_LEG, RIGHT_ARM, RIGHT, false, STANDING, false, 0, LEFT_LEG, IDLE",
    "LEFT_LEG, , RIGHT, false, STANDING, false, 3, RIGHT_LEG, HURT",
    "RIGHT_LEG, LEFT_LEG, RIGHT, false, STANDING, false, 0, , ",
    "RIGHT_LEG, , RIGHT, true, STANDING, false, 0, , ",
    "RIGHT_LEG, , RIGHT, false, CROUCHING, false, 0, , ",
    "RIGHT_LEG, , RIGHT, false, SLEEPING, false, 0, , ",
    "RIGHT_LEG, , RIGHT, false, STANDING, true, 0, , ",
    "RIGHT_ARM, , RIGHT, false, STANDING, false, 0, , "
  })
  @DisplayName(
      "only a body missing exactly one leg, upright on foot and not riding or flying, hobbles,"
          + " and it stands on the leg it still has")
  void readsTheBody(
      final BodyPart first,
      final BodyPart second,
      final Arm natural,
      final boolean aloft,
      final EntityPose pose,
      final boolean riding,
      final int hurtTime,
      final BodyPart leg,
      final Hobble.Motion motion) {
    BodyState body = BodyState.WHOLE;
    for (final BodyPart part : new BodyPart[] {first, second}) {
      if (part != null) {
        body = body.cut(part, 0L, 0);
      }
    }
    assertEquals(
        hobble(leg, motion),
        HobbleRules.of(HobbleRules.Cue.of(body, natural, aloft, pose, riding, 0.0F, hurtTime)));
  }
}
