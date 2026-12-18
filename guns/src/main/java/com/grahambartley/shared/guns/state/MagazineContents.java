package com.grahambartley.shared.guns.state;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;

public record MagazineContents(List<ItemStack> rounds) {

  public static final MagazineContents EMPTY = new MagazineContents(List.of());

  public static final Codec<MagazineContents> CODEC =
      ItemStack.CODEC.listOf().xmap(MagazineContents::new, MagazineContents::rounds);

  public static final PacketCodec<RegistryByteBuf, MagazineContents> PACKET_CODEC =
      ItemStack.LIST_PACKET_CODEC.xmap(MagazineContents::new, MagazineContents::rounds);

  public MagazineContents {
    rounds = Stacks.copies(rounds);
  }

  public int count() {
    return Stacks.count(rounds);
  }

  public boolean isEmpty() {
    return rounds.isEmpty();
  }

  public ItemStack top() {
    return Stacks.top(rounds);
  }

  public MagazineContents pushed(final ItemStack round) {
    return new MagazineContents(Stacks.pushed(rounds, round));
  }

  public MagazineContents popped() {
    return new MagazineContents(Stacks.popped(rounds));
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof MagazineContents contents && Stacks.same(rounds, contents.rounds);
  }

  @Override
  public int hashCode() {
    return Stacks.hash(rounds);
  }
}
