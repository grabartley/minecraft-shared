package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.pose.Bones;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;

final class HandSway {

  static final float SHARE = 0.5F;
  static final float FORWARD_RAISE = 80.0F * MathHelper.RADIANS_PER_DEGREE;
  static final float LIMIT = 45.0F * MathHelper.RADIANS_PER_DEGREE;
  static final float REACH_SHARE = 0.8F;
  static final float REACH_LIMIT = 4.0F;

  private HandSway() {}

  static Map<String, BonePose> of(final Animation clip, final float ticks) {
    final Map<String, BonePose> hands = new HashMap<>();
    for (final BoneAnimation bone : clip.boneAnimations()) {
      for (final Arm side : Arm.values()) {
        if (bone.boneName().equals(Bones.arm(side)) && BoneTracks.turns(bone)) {
          hands.put(
              Bones.hand(side),
              of(BoneTracks.angles(bone, ticks), BoneTracks.position(bone, ticks).z));
        }
      }
    }
    return hands;
  }

  static BonePose of(final Vector3f arm, final float back) {
    final Quaternionf turn =
        new Quaternionf()
            .rotateX(limited((arm.x - FORWARD_RAISE) * SHARE, LIMIT))
            .rotateY(limited(-arm.z * SHARE, LIMIT));
    final Vector3f reach =
        turn.transform(new Vector3f(0.0F, 0.0F, limited(back * REACH_SHARE, REACH_LIMIT)));
    return new BonePose(
        turn,
        new Vector3f(-reach.x, reach.y, reach.z),
        BonePose.REST.scale(),
        1.0F,
        1.0F,
        0.0F,
        0.0F);
  }

  private static float limited(final float value, final float limit) {
    return MathHelper.clamp(value, -limit, limit);
  }
}
