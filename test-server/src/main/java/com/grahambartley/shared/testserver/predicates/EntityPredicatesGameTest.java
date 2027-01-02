package com.grahambartley.shared.testserver.predicates;

import com.grahambartley.shared.predicates.api.EntityPredicates;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class EntityPredicatesGameTest implements FabricGameTest {

  private static final Identifier MARKED = Identifier.of("gb_test_server", "marked");
  private static final AttachmentType<NbtCompound> MARK =
      AttachmentRegistry.create(MARKED, builder -> builder.persistent(NbtCompound.CODEC));

  @GameTest(templateName = EMPTY_STRUCTURE, batchId = "EntityPredicatesGameTest")
  public void anEntityMatchesOnlyWhileItHoldsTheAttachment(final TestContext context) {
    final ArmorStandEntity stand = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos.ORIGIN);
    context.assertFalse(EntityPredicates.matches(stand, MARKED), "It should not match unmarked");
    stand.setAttached(MARK, new NbtCompound());
    context.assertTrue(EntityPredicates.matches(stand, MARKED), "It should match once marked");
    stand.removeAttached(MARK);
    context.assertFalse(
        EntityPredicates.matches(stand, MARKED), "It should stop matching with the mark gone");
    stand.discard();
    context.complete();
  }
}
