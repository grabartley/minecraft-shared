package com.grahambartley.shared.gore.particle;

import com.grahambartley.shared.gore.Gore;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class GoreParticles {

  public static final SimpleParticleType DROP = simple("blood_drop");
  public static final SimpleParticleType SPLAT = simple("blood_splat");

  private GoreParticles() {}

  public static void register() {}

  private static SimpleParticleType simple(final String path) {
    return Registry.register(Registries.PARTICLE_TYPE, Gore.id(path), FabricParticleTypes.simple());
  }
}
