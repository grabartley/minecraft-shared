package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;

class VanillaRigSpaceTest {

  static final float CLOSE = 2.0e-3F;

  private static PlayerEntityModel<LivingEntity> vanilla(final boolean slim) {
    final ModelPart root =
        TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, slim), 64, 64)
            .createModel();
    return new PlayerEntityModel<>(root, slim);
  }

  private static ModelPart part(final PlayerEntityModel<LivingEntity> model, final String bone) {
    final Function<String, ModelPart> parts =
        name ->
            switch (name) {
              case "body" -> model.body;
              case "head" -> model.head;
              case "right_arm" -> model.rightArm;
              case "left_arm" -> model.leftArm;
              case "right_leg" -> model.rightLeg;
              case "left_leg" -> model.leftLeg;
              default -> throw new IllegalArgumentException(name);
            };
    return parts.apply(bone);
  }

  private static List<Vector3f> vanillaCorners(final ModelPart part) {
    final List<Vector3f> corners = new ArrayList<>();
    part.forEachCuboid(
        new MatrixStack(),
        (entry, path, index, cuboid) -> {
          if (!path.isEmpty()) {
            return;
          }
          for (final float x : new float[] {cuboid.minX, cuboid.maxX}) {
            for (final float y : new float[] {cuboid.minY, cuboid.maxY}) {
              for (final float z : new float[] {cuboid.minZ, cuboid.maxZ}) {
                final Vector4f at =
                    entry
                        .getPositionMatrix()
                        .transform(new Vector4f(x / 16.0F, y / 16.0F, z / 16.0F, 1.0F));
                corners.add(new Vector3f(at.x(), at.y(), at.z()));
              }
            }
          }
        });
    return corners;
  }

  private static List<Vector3f> rigCorners(
      final GeoCube cube, final BiConsumer<MatrixStack, ModelPart> place, final ModelPart part) {
    final MatrixStack stack = new MatrixStack();
    place.accept(stack, part);
    return BakedRigs.corners(cube).stream()
        .map(
            point -> {
              final Vector4f at =
                  stack
                      .peek()
                      .getPositionMatrix()
                      .transform(new Vector4f(point.x(), point.y(), point.z(), 1.0F));
              return new Vector3f(at.x(), at.y(), at.z());
            })
        .toList();
  }

  private static void assertSameBox(final List<Vector3f> expected, final List<Vector3f> actual) {
    assertEquals(8, actual.size(), "rig cube corners");
    for (final Vector3f corner : expected) {
      assertTrue(
          actual.stream().anyMatch(point -> point.distance(corner) < CLOSE),
          "vanilla corner " + corner + " has no rig corner in " + actual);
    }
  }

  @ParameterizedTest(name = "{0} {1} turned ({2}, {3}, {4})")
  @CsvSource({
    "player_wide, body, 0, 0, 0",
    "player_wide, body, 0.5, 0, 0",
    "player_wide, body, 0.3, 0.4, -0.2",
    "player_wide, right_arm, -1.2, 0.2, 0.1",
    "player_wide, left_arm, 0.8, -0.3, -0.4",
    "player_wide, head, 0.4, 0.9, 0",
    "player_slim, body, 0.5, 0, 0",
    "player_slim, head, -0.3, -0.6, 0"
  })
  @DisplayName("a rig cube placed on a turned vanilla part lands exactly on that part's own box")
  void followsTurnedPart(
      final String rig, final String bone, final float pitch, final float yaw, final float roll)
      throws IOException {
    final PlayerEntityModel<LivingEntity> model = vanilla(rig.equals("player_slim"));
    final ModelPart part = part(model, bone);
    part.pitch = pitch;
    part.yaw = yaw;
    part.roll = roll;
    final BakedGeoModel baked = BakedRigs.load(rig);
    final GeoCube cube = BakedRigs.bone(baked, bone).getCubes().getFirst();
    assertSameBox(vanillaCorners(part), rigCorners(cube, VanillaRigSpace::onPart, part));
  }

  @ParameterizedTest(name = "{0} {1} moved to ({2}, {3}, {4})")
  @CsvSource({
    "player_wide, right_leg, -1.9, 12.2, 4",
    "player_wide, left_leg, 1.9, 12.2, 4",
    "player_slim, left_leg, 1.9, 13, -2",
    "player_slim, right_leg, -2.5, 11, 1"
  })
  @DisplayName("a rig cube beside a vanilla leg moves exactly as far as the leg's own box moves")
  void followsMovedLeg(
      final String rig, final String bone, final float x, final float y, final float z)
      throws IOException {
    final PlayerEntityModel<LivingEntity> model = vanilla(rig.equals("player_slim"));
    final ModelPart leg = part(model, bone);
    final GeoCube cube = BakedRigs.bone(BakedRigs.load(rig), bone).getCubes().getFirst();
    final Vector3f vanillaRest = centre(vanillaCorners(leg));
    final Vector3f rigRest = centre(rigCorners(cube, VanillaRigSpace::besidePart, leg));
    leg.pivotX = x;
    leg.pivotY = y;
    leg.pivotZ = z;
    final Vector3f vanillaMoved = centre(vanillaCorners(leg)).sub(vanillaRest);
    final Vector3f rigMoved =
        centre(rigCorners(cube, VanillaRigSpace::besidePart, leg)).sub(rigRest);
    assertTrue(
        rigMoved.distance(vanillaMoved) < CLOSE,
        "rig moved " + rigMoved + ", vanilla moved " + vanillaMoved);
  }

  private static Vector3f centre(final List<Vector3f> points) {
    final Vector3f sum = new Vector3f();
    points.forEach(sum::add);
    return sum.div(points.size());
  }
}
