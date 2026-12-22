package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record GunActionPayload(Action action) implements CustomPayload {

  public enum Action {
    INSPECT,
    BASH
  }

  public static final Id<GunActionPayload> ID = new Id<>(Guns.id("action"));

  public static final PacketCodec<ByteBuf, GunActionPayload> CODEC =
      PacketCodecs.indexed(index -> Action.values()[index], Action::ordinal)
          .xmap(GunActionPayload::new, GunActionPayload::action);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
