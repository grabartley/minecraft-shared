package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.Guns;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class GunParticles {

  public static final SimpleParticleType MUZZLE_WISP =
      Registry.register(
          Registries.PARTICLE_TYPE, Guns.id("muzzle_wisp"), FabricParticleTypes.simple());

  private GunParticles() {}

  public static void register() {}
}
