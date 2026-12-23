package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.network.SkillIds;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record PowerCuePayload(Identifier cue, Identifier skill, boolean starts, int ticks)
    implements CustomPayload {

  public static final CustomPayload.Id<PowerCuePayload> ID =
      new CustomPayload.Id<>(SkillsModule.id("power_cue"));

  public static final PacketCodec<RegistryByteBuf, PowerCuePayload> CODEC =
      PacketCodec.tuple(
          SkillIds.CODEC,
          PowerCuePayload::cue,
          SkillIds.CODEC,
          PowerCuePayload::skill,
          PacketCodecs.BOOL,
          PowerCuePayload::starts,
          PacketCodecs.VAR_INT,
          PowerCuePayload::ticks,
          PowerCuePayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
