package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import com.grahambartley.shared.gore.client.body.HumanoidParts;
import com.grahambartley.shared.gore.client.body.TestModels;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class VanillaBodyTest {

  private static final float CLOSE = 1.0e-5F;

  @Test
  @DisplayName("only humanoid models get a body, and each model keeps the one it got")
  void ofModel() {
    final var zombie = TestModels.zombie();
    assertSame(VanillaBody.of(zombie).orElseThrow(), VanillaBody.of(zombie).orElseThrow());
    assertTrue(VanillaBody.of(TestModels.illager()).isPresent());
    assertTrue(VanillaBody.of(TestModels.villager()).isPresent());
    assertTrue(VanillaBody.of(TestModels.cow()).isEmpty());
  }

  @Test
  @DisplayName("a thrown piece carries the limb and its outer layer")
  void pieceHasLayers() {
    final PlayerEntityModel<LivingEntity> player = TestModels.player();
    final VanillaBody body = VanillaBody.of(player).orElseThrow();
    assertEquals(
        LimbMesh.atRest(List.of(player.leftArm, player.leftSleeve)).toRig(),
        body.piece(BodyPart.LEFT_ARM));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("a zombie, whose limbs are the wide player's, needs no fit")
  void zombieUnfitted(final BodyPart part) {
    assertEquals(LimbFit.NONE, VanillaBody.of(TestModels.zombie()).orElseThrow().fit(part));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM", "RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("a skeleton's limbs, two pixels square against four, halve the wound across")
  void skeletonHalved(final BodyPart part) {
    final LimbFit fit = VanillaBody.of(TestModels.skeleton()).orElseThrow().fit(part);
    assertEquals(0.5F, fit.scaleX(), CLOSE, "width");
    assertEquals(0.5F, fit.scaleZ(), CLOSE, "depth");
  }

  @Test
  @DisplayName("a body only has a child scale for a baby")
  void childOnlyForBaby() {
    final ChildScale scale = ChildScale.of(true, 2.0F, 2.0F, 24.0F);
    final VanillaBody body =
        new VanillaBody(HumanoidParts.biped(TestModels.zombie()), Optional.of(scale));
    assertEquals(Optional.of(scale), body.child(true));
    assertEquals(Optional.empty(), body.child(false));
  }

  @Test
  @DisplayName("the head is never fitted")
  void headUnfitted() {
    assertEquals(
        LimbFit.NONE, VanillaBody.of(TestModels.skeleton()).orElseThrow().fit(BodyPart.HEAD));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_ARM", "LEFT_ARM"})
  @DisplayName("a villager's arms apart hang where the wide player's arms do, so need no fit")
  void villagerArmsUnfitted(final BodyPart part) {
    assertEquals(LimbFit.NONE, VanillaBody.of(TestModels.villager()).orElseThrow().fit(part));
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = BodyPart.class,
      names = {"RIGHT_LEG", "LEFT_LEG"})
  @DisplayName("a villager's legs are the wide player's size, so the wound is not scaled")
  void villagerLegsUnscaled(final BodyPart part) {
    final LimbFit fit = VanillaBody.of(TestModels.villager()).orElseThrow().fit(part);
    assertEquals(1.0F, fit.scaleX(), CLOSE, "width");
    assertEquals(1.0F, fit.scaleZ(), CLOSE, "depth");
  }
}
