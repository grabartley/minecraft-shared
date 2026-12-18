package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.body.BodyPart;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

class GeoPieceTest {

  private static Map<String, Boolean> walked(
      final String start, final BodyPart part, final boolean inCut) throws IOException {
    final BakedGeoModel model = BakedRigs.load("player_wide");
    final RigBody body = BakedRigs.body("player_wide");
    final Map<String, Boolean> drawn = new LinkedHashMap<>();
    GeoPiece.walk(
        new MatrixStack(),
        BakedRigs.bone(model, start),
        body,
        body.part(part).orElseThrow(),
        inCut,
        (stack, bone, cutEnd) -> drawn.put(bone.getName(), cutEnd));
    return drawn;
  }

  @Test
  @DisplayName("an arm piece draws the arm with its skin and the cut end with the wound")
  void arm() throws IOException {
    assertEquals(
        Map.of("right_arm", false, "right_arm_cut_end", true),
        walked("right_arm", BodyPart.RIGHT_ARM, false));
  }

  @Test
  @DisplayName("a leg piece carries its shin and never its armour bones")
  void leg() throws IOException {
    assertEquals(
        Map.of("right_leg", false, "right_leg_cut_end", true, "right_shin", false),
        walked("right_leg", BodyPart.RIGHT_LEG, false));
  }

  @Test
  @DisplayName("a walk that starts inside the cut draws everything below it as the wound")
  void insideCut() throws IOException {
    assertEquals(
        Map.of("right_arm", true, "right_arm_cut_end", true),
        walked("right_arm", BodyPart.RIGHT_ARM, true));
  }

  @Test
  @DisplayName("an anchor bone is skipped with everything below it")
  void anchor() throws IOException {
    assertEquals(Map.of(), walked("armor_right_arm", BodyPart.RIGHT_ARM, false));
  }

  @Test
  @DisplayName("a bone is drawn in its rest pose once one is saved, and in its own pose before")
  void restRotation() {
    final GeoBone bone = new GeoBone(null, "arm", false, null, null, null);
    bone.setRotX(0.5F);
    bone.setRotZ(-0.25F);
    assertEquals(new Vector3f(0.5F, 0.0F, -0.25F), GeoPiece.restRotation(bone));
    bone.saveInitialSnapshot();
    bone.setRotX(1.0F);
    bone.setRotY(0.75F);
    assertEquals(new Vector3f(0.5F, 0.0F, -0.25F), GeoPiece.restRotation(bone));
  }
}
