package com.grahambartley.shared.animation.client.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.animation.client.api.BonePose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RigSpaceTest {

  private static final float CLOSE = 1e-5F;
  private static final BonePose HALF_SHOWN =
      new BonePose(
          new Quaternionf().rotationX((float) Math.toRadians(90.0)),
          new Vector3f(2.0F, 4.0F, 6.0F),
          new Vector3f(3.0F, 1.0F, 1.0F),
          0.5F,
          0.5F,
          0.0F,
          0.0F);

  @Test
  @DisplayName("a half shown bone turns, moves and grows half way")
  void halfShown() {
    assertTrue(
        RigSpace.worldTurn(HALF_SHOWN)
            .equals(new Quaternionf().rotationX((float) Math.toRadians(45.0)), CLOSE));
    assertEquals(new Vector3f(-1.0F, 2.0F, 3.0F), RigSpace.worldMove(HALF_SHOWN));
    assertEquals(new Vector3f(2.0F, 1.0F, 1.0F), RigSpace.scale(HALF_SHOWN));
  }

  @Test
  @DisplayName("the vanilla model is upside down, so up in the rig is down in the model")
  void modelIsFlipped() {
    assertEquals(new Vector3f(1.0F, -2.0F, 3.0F), RigSpace.modelMove(HALF_SHOWN));
    final Vector3f world = RigSpace.worldTurn(HALF_SHOWN).transform(new Vector3f(1.0F, 2.0F, 3.0F));
    final Vector3f model =
        RigSpace.modelTurn(HALF_SHOWN).transform(new Vector3f(-1.0F, -2.0F, 3.0F));
    assertTrue(model.equals(new Vector3f(-world.x, -world.y, world.z), CLOSE));
  }

  @Test
  @DisplayName("a bone that is not shown keeps the pose the game gave it")
  void keepsResting() {
    final Quaternionf resting = new Quaternionf().rotationY(1.0F);
    assertTrue(RigSpace.modelTurnFrom(BonePose.REST, resting).equals(resting, CLOSE));
  }
}
