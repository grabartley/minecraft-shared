package com.grahambartley.shared.gore.client.wound;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

public final class GeoCubes {

  private GeoCubes() {}

  public static void draw(
      final MatrixStack stack,
      final GeoBone bone,
      final VertexConsumer buffer,
      final int light,
      final int overlay,
      final int colour) {
    for (final GeoCube cube : bone.getCubes()) {
      stack.push();
      RenderUtil.translateToPivotPoint(stack, cube);
      RenderUtil.rotateMatrixAroundCube(stack, cube);
      RenderUtil.translateAwayFromPivotPoint(stack, cube);
      final Matrix3f normals = stack.peek().getNormalMatrix();
      final Matrix4f pose = new Matrix4f(stack.peek().getPositionMatrix());
      for (final GeoQuad quad : cube.quads()) {
        if (quad == null) {
          continue;
        }
        final Vector3f normal = normals.transform(new Vector3f(quad.normal()));
        RenderUtil.fixInvertedFlatCube(cube, normal);
        for (final GeoVertex vertex : quad.vertices()) {
          final Vector4f at = pose.transform(new Vector4f(vertex.position(), 1.0F));
          buffer.vertex(
              at.x(),
              at.y(),
              at.z(),
              colour,
              vertex.texU(),
              vertex.texV(),
              overlay,
              light,
              normal.x(),
              normal.y(),
              normal.z());
        }
      }
      stack.pop();
    }
  }
}
