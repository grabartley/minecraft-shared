package com.grahambartley.shared.awareness.client.hud;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class ProjectionCapture {

  private static final Matrix4f PROJECTION = new Matrix4f();
  private static final Matrix4f VIEW = new Matrix4f();
  private static Vec3d camera = Vec3d.ZERO;
  private static float cameraYaw;
  private static boolean captured;

  private ProjectionCapture() {}

  public static void capture(final WorldRenderContext context) {
    PROJECTION.set(context.projectionMatrix());
    VIEW.set(context.positionMatrix());
    camera = context.camera().getPos();
    cameraYaw = context.camera().getYaw();
    captured = true;
  }

  public static boolean captured() {
    return captured;
  }

  public static Matrix4f projection() {
    return PROJECTION;
  }

  public static Matrix4f view() {
    return VIEW;
  }

  public static Vec3d camera() {
    return camera;
  }

  public static float cameraYaw() {
    return cameraYaw;
  }
}
