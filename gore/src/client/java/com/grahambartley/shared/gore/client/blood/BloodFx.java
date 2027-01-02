package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.Spray;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.client.wound.SeveredPieces;
import com.grahambartley.shared.gore.particle.DecalSurface;
import com.grahambartley.shared.gore.spray.SprayPayload;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class BloodFx {

  record Burst(
      int drops,
      double height,
      double speed,
      double spread,
      boolean allAround,
      int pools,
      SplatterLook look) {

    private static final Burst NONE = new Burst(0, 0.0, 0.0, 0.0, false, 0, SplatterLook.HIDDEN);

    static Burst of(final GoreLevel gore, final ParticlesMode particles, final Spray spray) {
      if (!drawn(gore, particles) || spray.drops() == 0) {
        return NONE;
      }
      return new Burst(
          share(gore, particles, spray.drops()),
          spray.height(),
          spray.speed(),
          spray.spread(),
          spray.allAround(),
          spray.pools(),
          SplatterLook.of(gore));
    }
  }

  static final int POOL_REACH = 2;
  static final float REDUCED_SHARE = 0.5F;
  static final float FEWER_PARTICLES_SHARE = 0.5F;

  private BloodFx() {}

  public static void register() {
    BloodParticleFactories.register();
    WoundBleeds.register();
    ClientPlayNetworking.registerGlobalReceiver(
        SprayPayload.ID,
        (payload, context) -> {
          final MinecraftClient client = context.client();
          final ClientWorld world = client.world;
          final Entity entity = world == null ? null : world.getEntityById(payload.entityId());
          if (entity != null) {
            if (payload.sever()) {
              SeveredPieces.blow(entity, payload.sprayYaw());
            }
            spray(client, world, entity, payload);
          }
        });
  }

  static boolean drawn(final GoreLevel gore, final ParticlesMode particles) {
    return SplatterLook.of(gore).drawn() && particles != ParticlesMode.MINIMAL;
  }

  static boolean loneDropDrawn(final GoreLevel gore, final float roll) {
    return roll < share(gore);
  }

  private static float share(final GoreLevel gore) {
    return switch (gore) {
      case FULL -> 1.0F;
      case REDUCED -> REDUCED_SHARE;
      case OFF -> 0.0F;
    };
  }

  static int share(final GoreLevel gore, final ParticlesMode particles, final int drops) {
    final float byParticles = particles == ParticlesMode.ALL ? 1.0F : FEWER_PARTICLES_SHARE;
    return Math.max(1, (int) (drops * share(gore) * byParticles));
  }

  public static Vec3d velocity(final float yawDegrees, final double speed, final double lift) {
    final float angle = yawDegrees * MathHelper.RADIANS_PER_DEGREE;
    return new Vec3d(MathHelper.cos(angle) * speed, lift, MathHelper.sin(angle) * speed);
  }

  private static Vec3d origin(
      final ClientWorld world, final Entity entity, final SprayPayload payload, final Burst burst) {
    if (payload.sever() && entity instanceof LivingEntity living) {
      final Optional<BodyPart> cut = Bodies.state(living).newestCut();
      if (cut.isPresent()) {
        return WoundBleeds.site(world, living, cut.get());
      }
    }
    final double height = Float.isNaN(payload.entryShare()) ? burst.height() : payload.entryShare();
    return entity.getPos().add(0.0, entity.getHeight() * height, 0.0);
  }

  private static void spray(
      final MinecraftClient client,
      final ClientWorld world,
      final Entity entity,
      final SprayPayload payload) {
    final Burst burst =
        Burst.of(GoreOptions.level(), client.options.getParticles().getValue(), payload.spray());
    if (burst.drops() == 0) {
      return;
    }
    final Random random = world.random;
    final Vec3d origin = origin(world, entity, payload, burst);
    final float yaw =
        Float.isNaN(payload.sprayYaw()) ? random.nextFloat() * 360.0F : payload.sprayYaw();
    for (int i = 0; i < burst.drops(); i++) {
      final Vec3d velocity =
          velocity(
                  burst.allAround() ? random.nextFloat() * 360.0F : yaw,
                  burst.speed() * (0.5 + random.nextDouble()),
                  0.04 + random.nextDouble() * 0.08)
              .add(
                  random.nextGaussian() * burst.spread(),
                  random.nextGaussian() * burst.spread(),
                  random.nextGaussian() * burst.spread());
      BloodParticleFactories.spawnDrop(client, origin, velocity, burst.look());
    }
    if (burst.pools() > 0) {
      DecalSurface.floorBelow(world, entity.getPos(), POOL_REACH)
          .ifPresent(
              floor ->
                  BloodParticleFactories.spawnSplat(
                      client, floor, Direction.UP, burst.look(), true));
    }
  }
}
