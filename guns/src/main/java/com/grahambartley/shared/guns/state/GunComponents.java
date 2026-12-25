package com.grahambartley.shared.guns.state;

import com.grahambartley.shared.guns.Guns;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Unit;

public final class GunComponents {

  public static final ComponentType<GunState> STATE =
      Registry.register(
          Registries.DATA_COMPONENT_TYPE,
          Guns.id("gun"),
          ComponentType.<GunState>builder()
              .codec(GunState.CODEC)
              .packetCodec(GunState.PACKET_CODEC)
              .build());

  public static final ComponentType<Unit> LIGHT_ON =
      Registry.register(
          Registries.DATA_COMPONENT_TYPE,
          Guns.id("light_on"),
          ComponentType.<Unit>builder()
              .codec(Codec.unit(Unit.INSTANCE))
              .packetCodec(PacketCodec.unit(Unit.INSTANCE))
              .build());

  private GunComponents() {}

  public static void register() {}

  public static GunState state(final ItemStack gun) {
    return gun.getOrDefault(STATE, GunState.EMPTY);
  }

  public static void set(final ItemStack gun, final GunState state) {
    gun.set(STATE, state);
  }
}
