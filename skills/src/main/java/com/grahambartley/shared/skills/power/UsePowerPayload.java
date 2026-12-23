package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.skills.network.SkillIds;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.function.ValueLists;

public record UsePowerPayload(Identifier pool, int slot, PowerHeading heading)
    implements CustomPayload {

  public static final CustomPayload.Id<UsePowerPayload> ID =
      new CustomPayload.Id<>(SkillsModule.id("use_power"));

  public static final PacketCodec<RegistryByteBuf, UsePowerPayload> CODEC =
      PacketCodec.tuple(
          SkillIds.CODEC,
          UsePowerPayload::pool,
          PacketCodecs.VAR_INT,
          UsePowerPayload::slot,
          PacketCodecs.indexed(
              ValueLists.createIdToValueFunction(
                  PowerHeading::ordinal,
                  PowerHeading.values(),
                  ValueLists.OutOfBoundsHandling.ZERO),
              PowerHeading::ordinal),
          UsePowerPayload::heading,
          UsePowerPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
