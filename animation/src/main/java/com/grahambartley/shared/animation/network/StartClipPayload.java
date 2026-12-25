package com.grahambartley.shared.animation.network;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import java.util.EnumSet;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record StartClipPayload(int entityId, ClipPlay play, int elapsed) implements CustomPayload {

  private static final PacketCodec<RegistryByteBuf, ClipPlay> PLAY =
      PacketCodec.ofStatic(StartClipPayload::write, StartClipPayload::read);

  public static final Id<StartClipPayload> ID = new Id<>(Animation.id("start_clip"));

  public static final PacketCodec<RegistryByteBuf, StartClipPayload> CODEC =
      PacketCodec.tuple(
          PacketCodecs.VAR_INT,
          StartClipPayload::entityId,
          PLAY,
          StartClipPayload::play,
          PacketCodecs.VAR_INT,
          StartClipPayload::elapsed,
          StartClipPayload::new);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }

  private static void write(final RegistryByteBuf buf, final ClipPlay play) {
    buf.writeIdentifier(play.clip().set());
    buf.writeString(play.clip().name());
    buf.writeIdentifier(play.channel().id());
    buf.writeVarInt(play.channel().priority());
    buf.writeBoolean(play.held());
    buf.writeByte(play.blendIn());
    buf.writeByte(play.blendOut());
    buf.writeVarInt(play.ticks());
    buf.writeEnumConstant(play.hand());
    buf.writeEnumSet(options(play), ClipOption.class);
  }

  private static ClipPlay read(final RegistryByteBuf buf) {
    return new ClipPlay(
        new Clip(buf.readIdentifier(), buf.readString()),
        new ClipChannel(buf.readIdentifier(), buf.readVarInt()),
        buf.readBoolean(),
        buf.readByte(),
        buf.readByte(),
        buf.readVarInt(),
        buf.readEnumConstant(ClipHand.class),
        buf.readEnumSet(ClipOption.class));
  }

  private static EnumSet<ClipOption> options(final ClipPlay play) {
    final EnumSet<ClipOption> options = EnumSet.noneOf(ClipOption.class);
    options.addAll(play.options());
    return options;
  }
}
