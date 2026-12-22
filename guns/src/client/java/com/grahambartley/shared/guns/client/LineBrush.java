package com.grahambartley.shared.guns.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

final class LineBrush {

  static final double WIDTH_PER_BLOCK = 0.0012;

  private LineBrush() {}

  static double halfWidth(final double width, final double distance) {
    return Math.max(width, distance * WIDTH_PER_BLOCK);
  }

  static Vec3d side(final Vec3d from, final Vec3d to) {
    return to.subtract(from).crossProduct(from).normalize();
  }

  static void line(
      final MatrixStack.Entry matrix,
      final VertexConsumer buffer,
      final Vec3d from,
      final Vec3d to,
      final double width,
      final int argb) {
    final Vec3d side = side(from, to);
    final Vec3d near = side.multiply(halfWidth(width, from.length()));
    final Vec3d far = side.multiply(halfWidth(width, to.length()));
    corner(matrix, buffer, from.subtract(near), argb);
    corner(matrix, buffer, from.add(near), argb);
    corner(matrix, buffer, to.add(far), argb);
    corner(matrix, buffer, to.subtract(far), argb);
  }

  static void dot(
      final MatrixStack.Entry matrix,
      final VertexConsumer buffer,
      final Vec3d at,
      final Vec3d up,
      final double width,
      final int argb) {
    final double half = halfWidth(width, at.length());
    final Vec3d high = up.multiply(half);
    final Vec3d wide = at.crossProduct(up).normalize().multiply(half);
    corner(matrix, buffer, at.subtract(wide).subtract(high), argb);
    corner(matrix, buffer, at.add(wide).subtract(high), argb);
    corner(matrix, buffer, at.add(wide).add(high), argb);
    corner(matrix, buffer, at.subtract(wide).add(high), argb);
  }

  private static void corner(
      final MatrixStack.Entry matrix, final VertexConsumer buffer, final Vec3d at, final int argb) {
    buffer.vertex(matrix, (float) at.x, (float) at.y, (float) at.z).color(argb);
  }
}
