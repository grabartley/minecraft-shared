package com.grahambartley.shared.animation.network;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipPlay;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;

final class ClipPlays {

  static final PacketCodec<RegistryByteBuf, ClipPlay> CODEC =
      PacketCodec.ofStatic(ClipPlays::write, ClipPlays::read);

  private ClipPlays() {}

  private static void write(final RegistryByteBuf buf, final ClipPlay play) {
    buf.writeIdentifier(play.clip().set());
    buf.writeString(play.clip().name());
    buf.writeIdentifier(play.channel().id());
    buf.writeVarInt(play.channel().priority());
    buf.writeBoolean(play.held());
    buf.writeByte(play.blendIn());
    buf.writeByte(play.blendOut());
    buf.writeVarInt(play.ticks());
    buf.writeBoolean(play.waitsForBlend());
    buf.writeBoolean(play.followsLook());
    buf.writeEnumConstant(play.hand());
  }

  private static ClipPlay read(final RegistryByteBuf buf) {
    return new ClipPlay(
        new Clip(buf.readIdentifier(), buf.readString()),
        new ClipChannel(buf.readIdentifier(), buf.readVarInt()),
        buf.readBoolean(),
        buf.readByte(),
        buf.readByte(),
        buf.readVarInt(),
        buf.readBoolean(),
        buf.readBoolean(),
        buf.readEnumConstant(ClipHand.class));
  }
}
