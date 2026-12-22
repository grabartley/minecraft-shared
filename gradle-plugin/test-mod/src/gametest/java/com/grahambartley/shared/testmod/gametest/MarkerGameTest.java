package com.grahambartley.shared.testmod.gametest;

import com.grahambartley.shared.testmod.TestMod;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class MarkerGameTest implements FabricGameTest {

  @GameTest(
      templateName = EMPTY_STRUCTURE,
      batchId = "MarkerGameTest.theMarkerItemIsRegisteredOnTheServer")
  public void theMarkerItemIsRegisteredOnTheServer(TestContext context) {
    context.assertTrue(
        Registries.ITEM.containsId(TestMod.MARKER_ID), TestMod.MARKER_ID + " is not registered");
    context.complete();
  }

  @GameTest(
      templateName = EMPTY_STRUCTURE,
      batchId = "MarkerGameTest.theAccessWidenerOpensLivingEntityJumping")
  public void theAccessWidenerOpensLivingEntityJumping(TestContext context) {
    HuskEntity husk = context.spawnEntity(EntityType.HUSK, 1, 2, 1);
    context.assertFalse(husk.jumping, "a freshly spawned husk is jumping");
    context.complete();
  }
}
