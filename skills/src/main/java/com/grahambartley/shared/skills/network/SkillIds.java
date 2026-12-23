package com.grahambartley.shared.skills.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

public final class SkillIds {

  public static final int MAX_LENGTH = 256;

  public static final PacketCodec<ByteBuf, Identifier> CODEC =
      PacketCodecs.string(MAX_LENGTH).xmap(Identifier::of, Identifier::toString);

  private SkillIds() {}
}
