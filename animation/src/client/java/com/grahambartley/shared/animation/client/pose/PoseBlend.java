package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BinaryOperator;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PoseBlend {

  private PoseBlend() {}

  public static ClipPose between(final ClipPose from, final ClipPose to, final float share) {
    if (share <= 0.0F) {
      return from;
    }
    return share >= 1.0F ? to : each(from, to, (a, b) -> between(a, b, share));
  }

  public static ClipPose over(final ClipPose lower, final ClipPose upper) {
    return each(lower, upper, PoseBlend::over);
  }

  static BonePose between(final BonePose from, final BonePose to, final float share) {
    return mix(
        from,
        to,
        MathHelper.lerp(share, from.turned(), to.turned()),
        share * to.turned(),
        MathHelper.lerp(share, from.moved(), to.moved()),
        share * to.moved(),
        MathHelper.lerp(share, from.still(), to.still()));
  }

  static BonePose over(final BonePose lower, final BonePose upper) {
    return mix(
        lower,
        upper,
        covered(lower.turned(), upper.turned()),
        upper.turned(),
        covered(lower.moved(), upper.moved()),
        upper.moved(),
        covered(lower.still(), upper.still()));
  }

  private static BonePose mix(
      final BonePose a,
      final BonePose b,
      final float turned,
      final float turnedByB,
      final float moved,
      final float movedByB,
      final float still) {
    final float turn = turned <= 0.0F ? 0.0F : turnedByB / turned;
    final float move = moved <= 0.0F ? 0.0F : movedByB / moved;
    return new BonePose(
        a.rotation().slerp(b.rotation(), turn, new Quaternionf()),
        a.position().lerp(b.position(), move, new Vector3f()),
        a.scale().lerp(b.scale(), move, new Vector3f()),
        turned,
        moved,
        MathHelper.lerp(turn, a.look(), b.look()),
        still);
  }

  private static float covered(final float lower, final float upper) {
    return lower + upper - lower * upper;
  }

  private static ClipPose each(
      final ClipPose a, final ClipPose b, final BinaryOperator<BonePose> blend) {
    return new ClipPose(each(a.body(), b.body(), blend), each(a.view(), b.view(), blend));
  }

  private static Map<String, BonePose> each(
      final Map<String, BonePose> a,
      final Map<String, BonePose> b,
      final BinaryOperator<BonePose> blend) {
    final Map<String, BonePose> blended = new HashMap<>();
    a.forEach(
        (bone, pose) -> blended.put(bone, blend.apply(pose, b.getOrDefault(bone, BonePose.REST))));
    b.forEach(
        (bone, pose) -> blended.computeIfAbsent(bone, name -> blend.apply(BonePose.REST, pose)));
    return blended;
  }
}
