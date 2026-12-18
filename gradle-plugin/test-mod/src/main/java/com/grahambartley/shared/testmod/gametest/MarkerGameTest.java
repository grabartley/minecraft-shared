package com.grahambartley.shared.testmod.gametest;

import com.grahambartley.shared.testmod.TestMod;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class MarkerGameTest implements FabricGameTest {

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void theMarkerItemIsRegisteredOnTheServer(TestContext context) {
    context.assertTrue(
        Registries.ITEM.containsId(TestMod.MARKER_ID), TestMod.MARKER_ID + " is not registered");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void theAccessWidenerOpensLivingEntityJumping(TestContext context) {
    ZombieEntity zombie = context.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
    context.assertFalse(zombie.jumping, "a freshly spawned zombie is jumping");
    context.complete();
  }
}
