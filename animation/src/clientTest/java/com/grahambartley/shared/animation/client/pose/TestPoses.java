package com.grahambartley.shared.animation.client.pose;

import com.grahambartley.shared.animation.client.api.BonePose;
import com.grahambartley.shared.animation.client.api.ClipPose;
import java.util.Map;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TestPoses {

  private TestPoses() {}

  public static BonePose bone(final Vector3f angles, final Vector3f position, final float weight) {
    return new BonePose(
        new Quaternionf().rotationZYX(angles.z, angles.y, angles.x),
        position,
        BonePose.REST.scale(),
        weight,
        weight,
        0.0F,
        0.0F);
  }

  public static BonePose raised(final double degrees) {
    return bone(new Vector3f((float) Math.toRadians(degrees), 0.0F, 0.0F), new Vector3f(), 1.0F);
  }

  static double raise(final BonePose bone) {
    return Math.toDegrees(bone.angles().x);
  }

  static ClipPose body(final Map<String, BonePose> bones) {
    return new ClipPose(bones, Map.of());
  }

  static ClipPose view(final Map<String, BonePose> bones) {
    return new ClipPose(Map.of(), bones);
  }
}
