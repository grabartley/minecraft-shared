package com.grahambartley.shared.skills.learn;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.network.SkillIds;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record LearnSkillPayload(Identifier skill, int rank) implements CustomPayload {

  public static final CustomPayload.Id<LearnSkillPayload> ID =
      new CustomPayload.Id<>(SkillsModule.id("learn"));

  public static final PacketCodec<RegistryByteBuf, LearnSkillPayload> CODEC =
      PacketCodec.tuple(
          SkillIds.CODEC,
          LearnSkillPayload::skill,
          PacketCodecs.VAR_INT,
          LearnSkillPayload::rank,
          LearnSkillPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
