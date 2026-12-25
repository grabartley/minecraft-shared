package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.client.particle.FlatDecalParticle;
import com.grahambartley.shared.gore.particle.GoreParticles;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BloodParticleFactories {

  private static SpriteProvider drops;
  private static SpriteProvider splats;

  private BloodParticleFactories() {}

  static void register() {
    register(GoreParticles.DROP, sprites -> drops = sprites);
    register(GoreParticles.SPLAT, sprites -> splats = sprites);
  }

  private static void register(final SimpleParticleType type, final Consumer<SpriteProvider> keep) {
    ParticleFactoryRegistry.getInstance()
        .register(
            type,
            sprites -> {
              keep.accept(sprites);
              return (ParticleFactory<SimpleParticleType>)
                  (particle, world, x, y, z, vx, vy, vz) -> null;
            });
  }

  static void spawnDrop(
      final MinecraftClient client, final Vec3d at, final Vec3d velocity, final SplatterLook look) {
    if (client.world != null && drops != null) {
      client.particleManager.addParticle(
          new BloodDropParticle(client.world, at, velocity, drops, look));
    }
  }

  static void spawnSplat(
      final MinecraftClient client,
      final Vec3d contact,
      final Direction face,
      final SplatterLook look,
      final boolean pool) {
    if (client.world != null && splats != null) {
      FlatDecalParticle.place(
          client.particleManager,
          new BloodSplatParticle(client.world, contact, face, splats, look, pool));
    }
  }
}
