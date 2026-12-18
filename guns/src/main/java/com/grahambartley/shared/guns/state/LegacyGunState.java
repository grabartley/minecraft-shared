package com.grahambartley.shared.guns.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record LegacyGunState(int powder, ItemStack round, int steps, int fouling, int sparks) {

  public static final int STEPS = 3;

  public static final Codec<LegacyGunState> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("powder", 0)
                          .forGetter(LegacyGunState::powder),
                      ItemStack.OPTIONAL_CODEC
                          .optionalFieldOf("round", ItemStack.EMPTY)
                          .forGetter(LegacyGunState::round),
                      Codec.intRange(0, STEPS)
                          .optionalFieldOf("steps", 0)
                          .forGetter(LegacyGunState::steps),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("fouling", 0)
                          .forGetter(LegacyGunState::fouling),
                      Codec.intRange(0, GunState.SPARK_WRAP)
                          .optionalFieldOf("sparks", 0)
                          .forGetter(LegacyGunState::sparks))
                  .apply(instance, LegacyGunState::new));

  public static final PacketCodec<RegistryByteBuf, LegacyGunState> PACKET_CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          LegacyGunState::powder,
          ItemStack.OPTIONAL_PACKET_CODEC,
          LegacyGunState::round,
          PacketCodecs.VAR_INT,
          LegacyGunState::steps,
          PacketCodecs.VAR_INT,
          LegacyGunState::fouling,
          PacketCodecs.VAR_INT,
          LegacyGunState::sparks,
          LegacyGunState::new);

  public LegacyGunState {
    round = round.copy();
  }

  public GunState moved() {
    final boolean finished = steps >= STEPS;
    return GunState.EMPTY
        .withCharge(powder)
        .withChamber(round)
        .withProgress(finished ? 0 : steps)
        .withWear(fouling)
        .withSparks(sparks);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof LegacyGunState state
        && powder == state.powder
        && steps == state.steps
        && fouling == state.fouling
        && sparks == state.sparks
        && ItemStack.areEqual(round, state.round);
  }

  @Override
  public int hashCode() {
    return (((powder * 31 + steps) * 31 + fouling) * 31 + sparks) * 31 + ItemStack.hashCode(round);
  }
}
