package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Arm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class HandedPose {

  private HandedPose() {}

  public static ClipPose of(final ClipPose authored, final ClipPlay play, final Arm mainArm) {
    final Arm side = play.hand().arm(mainArm);
    final Map<String, BonePose> body = of(authored.body(), side, play);
    if (play.has(ClipOption.KEEPS_HEAD_STILL)) {
      body.put(Bones.HEAD, body.getOrDefault(Bones.HEAD, BonePose.REST).ignoringLook(1.0F));
    }
    return new ClipPose(body, of(authored.view(), side, play));
  }

  private static Map<String, BonePose> of(
      final Map<String, BonePose> authored, final Arm side, final ClipPlay play) {
    final Map<String, BonePose> held = new HashMap<>();
    authored.forEach(
        (name, pose) -> {
          final String bone = side == Arm.LEFT ? Bones.mirrored(name) : name;
          if (!play.hand().oneArm() || Bones.ofArm(bone, side)) {
            final BonePose sided = side == Arm.LEFT ? mirrored(pose) : pose;
            held.put(bone, play.has(ClipOption.FOLLOWS_LOOK) ? sided.following(1.0F) : sided);
          }
        });
    return held;
  }

  private static BonePose mirrored(final BonePose pose) {
    return new BonePose(
        new Quaternionf(
            pose.rotation().x(), -pose.rotation().y(), -pose.rotation().z(), pose.rotation().w()),
        new Vector3f(-pose.position().x(), pose.position().y(), pose.position().z()),
        pose.scale(),
        pose.turned(),
        pose.moved(),
        pose.look(),
        pose.still());
  }
}
