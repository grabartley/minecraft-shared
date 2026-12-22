package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.function.ValueLists;

public record GunActionPayload(Action action) implements CustomPayload {

  public enum Action {
    INSPECT,
    BASH
  }

  public static final Id<GunActionPayload> ID = new Id<>(Guns.id("action"));

  private static final IntFunction<Action> BY_INDEX =
      ValueLists.createIdToValueFunction(
          Action::ordinal, Action.values(), ValueLists.OutOfBoundsHandling.ZERO);

  public static final PacketCodec<ByteBuf, GunActionPayload> CODEC =
      PacketCodecs.indexed(BY_INDEX, Action::ordinal)
          .xmap(GunActionPayload::new, GunActionPayload::action);

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
