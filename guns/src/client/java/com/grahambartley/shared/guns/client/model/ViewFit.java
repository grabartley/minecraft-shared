package com.grahambartley.shared.guns.client.model;

import java.util.List;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.json.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ViewFit {

  private static final float MIDDLE = 0.5F;

  private record Seen(Vector3f middle, float size) {}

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
    if (after.size() <= before.size()) {
      return view;
    }
    final float share = before.size() / after.size();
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
        new Vector3f(least).add(most).mul(MIDDLE),
        Math.max(most.x() - least.x(), most.y() - least.y()));
  }
}
