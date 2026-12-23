package com.grahambartley.shared.skills.bar;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.network.SkillIds;
import java.util.Optional;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PlacePowerPayload(Identifier pool, int slot, Optional<Identifier> skill)
    implements CustomPayload {

  public static final CustomPayload.Id<PlacePowerPayload> ID =
      new CustomPayload.Id<>(SkillsModule.id("place_power"));

  public static final PacketCodec<RegistryByteBuf, PlacePowerPayload> CODEC =
      PacketCodec.tuple(
          SkillIds.CODEC,
          PlacePowerPayload::pool,
          PacketCodecs.VAR_INT,
          PlacePowerPayload::slot,
          PacketCodecs.optional(SkillIds.CODEC),
          PlacePowerPayload::skill,
          PlacePowerPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
