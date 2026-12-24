package com.grahambartley.shared.guns.client.model;

import java.util.List;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ViewFit {

  private static final float MIDDLE = 0.5F;

  private static final float ROUNDING = 1.0E-4F;

  private record Seen(Vector3f middle, Vector3f reach) {

    float size() {
      return Math.max(reach.x(), reach.y());
    }

    boolean squareHolds(final Seen other) {
      return Math.abs(other.middle.x() - middle.x()) + other.reach.x() <= size() + ROUNDING
          && Math.abs(other.middle.y() - middle.y()) + other.reach.y() <= size() + ROUNDING;
    }
  }

  private ViewFit() {}

  static ModelTransformation fitted(
      final ModelTransformation views, final List<BakedQuad> bare, final List<BakedQuad> fitted) {
    return new ModelTransformation(
        views.thirdPersonLeftHand,
        views.thirdPersonRightHand,
        views.firstPersonLeftHand,
        views.firstPersonRightHand,
        views.head,
        fitted(views.gui, bare, fitted),
        views.ground,
        fitted(views.fixed, bare, fitted));
  }

  static Transformation fitted(
      final Transformation view, final List<BakedQuad> bare, final List<BakedQuad> fitted) {
    if (bare.isEmpty() || fitted.isEmpty()) {
      return view;
    }
    final Seen before = seen(view, bare);
    final Seen after = seen(view, fitted);
    if (before.squareHolds(after)) {
      return view;
    }
    final float share = Math.min(1.0F, before.size() / after.size());
    return new Transformation(
        view.rotation,
        new Vector3f(view.translation)
            .add(before.middle())
            .sub(new Vector3f(after.middle()).mul(share)),
        new Vector3f(view.scale).mul(share));
  }

  private static Seen seen(final Transformation view, final List<BakedQuad> quads) {
    final Quaternionf turn =
        new Quaternionf()
            .rotationXYZ(
                (float) Math.toRadians(view.rotation.x()),
                (float) Math.toRadians(view.rotation.y()),
                (float) Math.toRadians(view.rotation.z()));
    final Vector3f least = new Vector3f(Float.POSITIVE_INFINITY);
    final Vector3f most = new Vector3f(Float.NEGATIVE_INFINITY);
    for (final BakedQuad quad : quads) {
      final int[] vertices = quad.getVertexData();
      final int stride = vertices.length / PartQuads.CORNERS;
      for (int corner = 0; corner < vertices.length; corner += stride) {
        final Vector3f point =
            new Vector3f(
                    Float.intBitsToFloat(vertices[corner]),
                    Float.intBitsToFloat(vertices[corner + 1]),
                    Float.intBitsToFloat(vertices[corner + 2]))
                .sub(MIDDLE, MIDDLE, MIDDLE)
                .mul(view.scale)
                .rotate(turn);
        least.min(point);
        most.max(point);
      }
    }
    return new Seen(
        new Vector3f(least).add(most).mul(MIDDLE), new Vector3f(most).sub(least).mul(MIDDLE));
  }
}
