package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;

class GeoCubesTest {

  static final class Capture implements VertexConsumer {
    final List<Vector3f> points = new ArrayList<>();
    final List<Integer> colours = new ArrayList<>();

    @Override
    public VertexConsumer vertex(final float x, final float y, final float z) {
      points.add(new Vector3f(x, y, z));
      return this;
    }

    @Override
    public VertexConsumer color(final int red, final int green, final int blue, final int alpha) {
      colours.add((alpha << 24) | (red << 16) | (green << 8) | blue);
      return this;
    }

    @Override
    public VertexConsumer texture(final float u, final float v) {
      return this;
    }

    @Override
    public VertexConsumer overlay(final int u, final int v) {
      return this;
    }

    @Override
    public VertexConsumer light(final int u, final int v) {
      return this;
    }

    @Override
    public VertexConsumer normal(final float x, final float y, final float z) {
      return this;
    }
  }

  @ParameterizedTest(name = "{0} {1}")
  @CsvSource({
    "player_wide, right_arm_wound",
    "player_slim, head_wound",
    "player_slim, left_leg_stump",
    "player_wide, right_arm_cut_end"
  })
  @DisplayName("a bone's cubes are drawn where the rig puts them, four corners a face")
  void drawsCubes(final String rig, final String name) throws IOException {
    final GeoBone bone = BakedRigs.bone(BakedRigs.load(rig), name);
    final Capture capture = new Capture();
    GeoCubes.draw(new MatrixStack(), bone, capture, 0xF000F0, 0, 0x80FFFFFF);
    int faces = 0;
    for (final GeoCube cube : bone.getCubes()) {
      for (final var quad : cube.quads()) {
        faces += quad == null ? 0 : 1;
      }
    }
    assertEquals(faces * 4, capture.points.size());
    for (final GeoCube cube : bone.getCubes()) {
      for (final Vector3f corner : BakedRigs.corners(cube)) {
        assertTrue(
            capture.points.stream().anyMatch(point -> point.distance(corner) < 1.0e-5F),
            "corner " + corner + " was not drawn");
      }
    }
    assertTrue(capture.colours.stream().allMatch(colour -> colour == 0x80FFFFFF));
  }
}
