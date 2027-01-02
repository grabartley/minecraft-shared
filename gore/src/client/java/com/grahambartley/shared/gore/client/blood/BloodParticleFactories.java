package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.api.BloodParticles;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.client.particle.FlatDecalParticle;
import com.grahambartley.shared.gore.particle.GoreParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BloodParticleFactories {

  private static SpriteProvider drops;
  private static SpriteProvider splats;

  private BloodParticleFactories() {}

  static void register() {
    ParticleFactoryRegistry.getInstance()
        .register(
            BloodParticles.DROP,
            sprites -> {
              drops = sprites;
              return (particle, world, x, y, z, vx, vy, vz) ->
                  loneDrop(world, new Vec3d(x, y, z), new Vec3d(vx, vy, vz), sprites);
            });
    ParticleFactoryRegistry.getInstance()
        .register(
            GoreParticles.SPLAT,
            sprites -> {
              splats = sprites;
              return (particle, world, x, y, z, vx, vy, vz) -> null;
            });
  }

  private static BloodDropParticle loneDrop(
      final ClientWorld world, final Vec3d at, final Vec3d velocity, final SpriteProvider sprites) {
    final GoreLevel gore = GoreOptions.level();
    return BloodFx.loneDropDrawn(gore, world.random.nextFloat())
        ? new BloodDropParticle(world, at, velocity, sprites, SplatterLook.of(gore))
        : null;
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
