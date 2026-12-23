package com.grahambartley.shared.journal.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import vazkii.patchouli.api.PatchouliAPI;

public final class JournalItem extends Item {

  private final Identifier book;

  public JournalItem(final Identifier book, final Settings settings) {
    super(settings);
    this.book = book;
  }

  @Override
  public TypedActionResult<ItemStack> use(
      final World world, final PlayerEntity user, final Hand hand) {
    if (user instanceof ServerPlayerEntity reader) {
      PatchouliAPI.get().openBookGUI(reader, book);
    }
    return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
  }
}
