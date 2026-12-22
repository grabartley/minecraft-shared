package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.client.api.LimbModel;
import com.grahambartley.shared.gore.client.api.LimbPass;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

class LimbBonesTest {

  @ParameterizedTest(name = "{1} drawn at {0}")
  @CsvSource({"right_arm, left_arm", "left_leg, right_leg", "head, head"})
  @DisplayName("a limb is drawn moved from its own joint onto the rig's joint")
  void drawsAtTheRigJoint(final String rigBone, final String limbBone) throws IOException {
    final BakedGeoModel model = BakedRigs.load("player_wide");
    final GeoBone rig = BakedRigs.bone(model, rigBone);
    final GeoBone limb = BakedRigs.bone(model, limbBone);
    final GeoCubesTest.Capture own = new GeoCubesTest.Capture();
    GeoCubes.draw(new MatrixStack(), limb, own, 0xF000F0, 0, -1);
    final GeoCubesTest.Capture moved = new GeoCubesTest.Capture();
    LimbBones.drawAt(new MatrixStack(), rig, limb, moved, 0xF000F0, 0);
    final Vector3f shift =
        new Vector3f(
            (rig.getPivotX() - limb.getPivotX()) / 16.0F,
            (rig.getPivotY() - limb.getPivotY()) / 16.0F,
            (rig.getPivotZ() - limb.getPivotZ()) / 16.0F);
    assertEquals(own.points.size(), moved.points.size());
    for (int i = 0; i < own.points.size(); i++) {
      final Vector3f expected = new Vector3f(own.points.get(i)).add(shift);
      assertEquals(0.0F, expected.distance(moved.points.get(i)), 1.0e-5F, "point " + i);
    }
  }

  @ParameterizedTest(name = "{0}, rig names [{1}], suffix [{2}]: {3}")
  @CsvSource({
    "RIGHT_ARM, '', '', right_arm",
    "RIGHT_ARM, right_arm_slim, '', right_arm_slim",
    "RIGHT_ARM, right_arm_slim, _flesh, right_arm_slim_flesh",
    "HEAD, '', _flesh, head_flesh",
    "LEFT_LEG, '', '', left_leg"
  })
  @DisplayName("a pass draws the piece the rig names for the part, with the pass's own suffix")
  void boneName(
      final BodyPart part, final String named, final String suffix, final String expected) {
    final RigPart rig =
        new RigPart(
            "bone",
            Optional.empty(),
            "wound",
            "cut",
            named.isEmpty() ? Optional.empty() : Optional.of(named),
            List.of());
    assertEquals(
        expected,
        LimbBones.boneName(
            new LimbPass(
                new LimbModel(
                    Identifier.of("test", "geo/entity/limb.geo.json"),
                    Identifier.of("test", "textures/entity/limb.png")),
                suffix,
                Set.of(part)),
            rig,
            part));
  }
}
