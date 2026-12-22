package com.grahambartley.shared.testserver.chunks;

import com.grahambartley.shared.chunks.ChunkEntities;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;

public final class ChunkEntitiesGameTest implements FabricGameTest {

  private static final ChunkPos NEVER_LOADED = new ChunkPos(1_000_000, 1_000_000);

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void aChunkIsShownOnlyWhileItsEntitiesCanBeFound(final TestContext context) {
    final ServerWorld world = context.getWorld();
    final ArmorStandEntity stand = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos.ORIGIN);
    final ChunkPos chunk = stand.getChunkPos();
    final Box around = stand.getBoundingBox().expand(1.0);
    final boolean shownBefore = ChunkEntities.shown(world, chunk);
    final boolean tickingBefore = world.shouldTickEntity(stand.getBlockPos());
    final boolean foundBefore =
        !world.getEntitiesByClass(ArmorStandEntity.class, around, stand::equals).isEmpty();
    final boolean[] whileHidden =
        ChunkEntities.whileHidden(
            world,
            chunk,
            () ->
                new boolean[] {
                  world.isChunkLoaded(chunk.toLong()),
                  ChunkEntities.shown(world, chunk),
                  !world.getEntitiesByClass(ArmorStandEntity.class, around, stand::equals).isEmpty()
                });
    final boolean shownAfter = ChunkEntities.shown(world, chunk);
    final boolean tickingAfter = world.shouldTickEntity(stand.getBlockPos());
    final boolean foundAfter =
        !world.getEntitiesByClass(ArmorStandEntity.class, around, stand::equals).isEmpty();
    stand.discard();
    context.assertTrue(
        shownBefore && foundBefore, "A loaded chunk's entities should be shown and found");
    context.assertTrue(whileHidden[0], "A hidden chunk's entities should still count as read");
    context.assertFalse(whileHidden[1], "A hidden chunk should not count as shown");
    context.assertFalse(whileHidden[2], "A hidden chunk's entities should not be found");
    context.assertTrue(shownAfter && foundAfter, "The chunk should be shown again afterwards");
    context.assertTrue(
        tickingBefore && tickingAfter, "The chunk should tick its entities again afterwards");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void aChunkIsShownAgainWhenTheActionFails(final TestContext context) {
    final ServerWorld world = context.getWorld();
    final ArmorStandEntity stand = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos.ORIGIN);
    final ChunkPos chunk = stand.getChunkPos();
    boolean failed = false;
    try {
      ChunkEntities.whileHidden(
          world,
          chunk,
          () -> {
            throw new IllegalArgumentException("the action failed");
          });
    } catch (final IllegalArgumentException expected) {
      failed = true;
    }
    final boolean shown = ChunkEntities.shown(world, chunk);
    final boolean found =
        !world
            .getEntitiesByClass(
                ArmorStandEntity.class, stand.getBoundingBox().expand(1.0), stand::equals)
            .isEmpty();
    stand.discard();
    context.assertTrue(failed, "The action's failure should reach the caller");
    context.assertTrue(shown && found, "The chunk should be shown again after a failed action");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void aChunkThatNeverLoadedIsNotShown(final TestContext context) {
    context.assertFalse(
        ChunkEntities.shown(context.getWorld(), NEVER_LOADED),
        "A chunk that never loaded should not count as shown");
    context.complete();
  }

  @GameTest(templateName = EMPTY_STRUCTURE)
  public void onlyAShownChunkCanBeHidden(final TestContext context) {
    boolean refused = false;
    try {
      ChunkEntities.whileHidden(context.getWorld(), NEVER_LOADED, () -> true);
    } catch (final IllegalStateException expected) {
      refused = true;
    }
    context.assertTrue(refused, "Hiding a chunk that is not shown should be refused");
    context.complete();
  }
}
