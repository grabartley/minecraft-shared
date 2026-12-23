package com.grahambartley.shared.guns.network;

import com.grahambartley.shared.guns.Guns;
import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public record CasingPayload(
    int holder,
    boolean mainHand,
    Item item,
    Identifier sound,
    int count,
    int delay,
    boolean dropped)
    implements CustomPayload {

  public static final Id<CasingPayload> ID = new Id<>(Guns.id("casing"));

  private static final PacketCodec<RegistryByteBuf, Item> ITEM =
      PacketCodecs.registryValue(RegistryKeys.ITEM);

  public static final PacketCodec<RegistryByteBuf, CasingPayload> CODEC =
      new PacketCodec<>() {
        @Override
        public CasingPayload decode(final RegistryByteBuf buf) {
          return new CasingPayload(
              buf.readVarInt(),
              buf.readBoolean(),
              ITEM.decode(buf),
              buf.readIdentifier(),
              buf.readVarInt(),
              buf.readVarInt(),
              buf.readBoolean());
        }

        @Override
        public void encode(final RegistryByteBuf buf, final CasingPayload payload) {
          buf.writeVarInt(payload.holder());
          buf.writeBoolean(payload.mainHand());
          ITEM.encode(buf, payload.item());
          buf.writeIdentifier(payload.sound());
          buf.writeVarInt(payload.count());
          buf.writeVarInt(payload.delay());
          buf.writeBoolean(payload.dropped());
        }
      };

  @Override
  public Id<? extends CustomPayload> getId() {
    return ID;
  }
}
