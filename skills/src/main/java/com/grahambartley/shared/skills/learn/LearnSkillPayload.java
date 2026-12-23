package com.grahambartley.shared.skills.learn;

import com.grahambartley.shared.skills.SkillsModule;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record LearnSkillPayload(Identifier skill, int rank) implements CustomPayload {

  static final int MAX_ID_LENGTH = 256;

  public static final CustomPayload.Id<LearnSkillPayload> ID =
      new CustomPayload.Id<>(SkillsModule.id("learn"));

  public static final PacketCodec<RegistryByteBuf, LearnSkillPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.string(MAX_ID_LENGTH).xmap(Identifier::of, Identifier::toString),
          LearnSkillPayload::skill,
          PacketCodecs.VAR_INT,
          LearnSkillPayload::rank,
          LearnSkillPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
