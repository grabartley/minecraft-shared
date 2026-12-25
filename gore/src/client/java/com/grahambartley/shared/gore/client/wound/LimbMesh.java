package com.grahambartley.shared.gore.client.wound;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public record LimbMesh(List<LimbMesh.Face> faces) {

  public record Corner(Vector3f pos, float u, float v) {}

  public record Face(List<Corner> corners, Vector3f normal) {}

  static final int QUAD = 4;
  static final float STUMP = 3.0F / VanillaRigSpace.PIXEL;

  public LimbMesh {
    faces = List.copyOf(faces);
  }

  public static LimbMesh atRest(final List<ModelPart> parts) {
    final Capture capture = new Capture();
    for (final ModelPart part : parts) {
      final ModelTransform pose = part.getTransform();
      final boolean visible = part.visible;
      part.setTransform(part.getDefaultTransform());
      part.visible = true;
      try {
        part.render(new MatrixStack(), capture, 0, 0, -1);
      } finally {
        part.setTransform(pose);
        part.visible = visible;
      }
    }
    return new LimbMesh(capture.faces);
  }

  public LimbMesh stump() {
    return new LimbMesh(clipBelow(bounds().min().y() + STUMP));
  }

  public LimbMesh toRig() {
    final List<Face> flipped = new ArrayList<>();
    for (final Face face : faces) {
      final List<Corner> corners = new ArrayList<>();
      for (final Corner corner : face.corners()) {
        final Vector3f pos = corner.pos();
        corners.add(
            new Corner(
                new Vector3f(-pos.x(), VanillaRigSpace.MODEL_DROP - pos.y(), pos.z()),
                corner.u(),
                corner.v()));
      }
      final Vector3f normal = face.normal();
      flipped.add(new Face(corners, new Vector3f(-normal.x(), -normal.y(), normal.z())));
    }
    return new LimbMesh(flipped);
  }

  public Bounds bounds() {
    final Vector3f min = new Vector3f(Float.MAX_VALUE);
    final Vector3f max = new Vector3f(-Float.MAX_VALUE);
    for (final Face face : faces) {
      for (final Corner corner : face.corners()) {
        min.min(corner.pos());
        max.max(corner.pos());
      }
    }
    return faces.isEmpty() ? Bounds.EMPTY : new Bounds(min, max);
  }

  public void draw(
      final MatrixStack stack,
      final VertexConsumer buffer,
      final int light,
      final int overlay,
      final int colour) {
    final Matrix4f pose = stack.peek().getPositionMatrix();
    final Matrix3f normals = stack.peek().getNormalMatrix();
    for (final Face face : faces) {
      final Vector3f normal = normals.transform(new Vector3f(face.normal()));
      for (final Corner corner : face.corners()) {
        final Vector4f at = pose.transform(new Vector4f(corner.pos(), 1.0F));
        buffer.vertex(
            at.x(),
            at.y(),
            at.z(),
            colour,
            corner.u(),
            corner.v(),
            overlay,
            light,
            normal.x(),
            normal.y(),
            normal.z());
      }
    }
  }

  private List<Face> clipBelow(final float limit) {
    final List<Face> kept = new ArrayList<>();
    for (final Face face : faces) {
      final List<Corner> corners = clip(face.corners(), limit);
      for (int first = 1; first + 1 < corners.size(); first += 2) {
        kept.add(
            new Face(
                List.of(
                    corners.getFirst(),
                    corners.get(first),
                    corners.get(first + 1),
                    corners.get(Math.min(first + 2, corners.size() - 1))),
                face.normal()));
      }
    }
    return kept;
  }

  private static List<Corner> clip(final List<Corner> corners, final float limit) {
    final List<Corner> kept = new ArrayList<>();
    for (int i = 0; i < corners.size(); i++) {
      final Corner from = corners.get(i);
      final Corner to = corners.get((i + 1) % corners.size());
      final boolean fromIn = from.pos().y() <= limit;
      final boolean toIn = to.pos().y() <= limit;
      if (fromIn) {
        kept.add(from);
      }
      if (fromIn != toIn) {
        kept.add(between(from, to, (limit - from.pos().y()) / (to.pos().y() - from.pos().y())));
      }
    }
    return kept;
  }

  private static Corner between(final Corner from, final Corner to, final float share) {
    return new Corner(
        new Vector3f(from.pos()).lerp(to.pos(), share),
        from.u() + (to.u() - from.u()) * share,
        from.v() + (to.v() - from.v()) * share);
  }

  public record Bounds(Vector3f min, Vector3f max) {

    public static final Bounds EMPTY = new Bounds(new Vector3f(), new Vector3f());

    public Vector3f centre() {
      return new Vector3f(min).add(max).mul(0.5F);
    }
  }

  private static final class Capture implements VertexConsumer {

    private final List<Face> faces = new ArrayList<>();
    private final List<Corner> corners = new ArrayList<>();

    @Override
    public void vertex(
        final float x,
        final float y,
        final float z,
        final int color,
        final float u,
        final float v,
        final int overlay,
        final int light,
        final float normalX,
        final float normalY,
        final float normalZ) {
      corners.add(new Corner(new Vector3f(x, y, z), u, v));
      if (corners.size() == QUAD) {
        faces.add(new Face(List.copyOf(corners), new Vector3f(normalX, normalY, normalZ)));
        corners.clear();
      }
    }

    @Override
    public VertexConsumer vertex(final float x, final float y, final float z) {
      throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer color(final int red, final int green, final int blue, final int alpha) {
      throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer texture(final float u, final float v) {
      throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer overlay(final int u, final int v) {
      throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer light(final int u, final int v) {
      throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer normal(final float x, final float y, final float z) {
      throw new UnsupportedOperationException();
    }
  }
}
