package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.fire.GunParticles;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.network.WispPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class MuzzleWisps {

  static final int MOST = 3;
  static final double RISE = 0.03;

  private static final LatestPerHolder<Wisp> WISPS = new LatestPerHolder<>(MOST);
  private static final Matrix4f WORLD_TO_SCREEN = new Matrix4f();
  private static boolean worldDrawsEntities;

  private MuzzleWisps() {}

  static void register() {
    ParticleFactoryRegistry.getInstance()
        .register(
            GunParticles.MUZZLE_WISP,
            sprites ->
                (type, world, x, y, z, velocityX, velocityY, velocityZ) ->
                    new WispParticle(
                        world,
                        new Vec3d(x, y, z),
                        new Vec3d(velocityX, velocityY, velocityZ),
                        sprites));
    WorldRenderEvents.BEFORE_ENTITIES.register(context -> worldDrawsEntities = true);
    WorldRenderEvents.AFTER_ENTITIES.register(context -> worldDrawsEntities = false);
  }

  static void add(final MinecraftClient client, final WispPayload payload) {
    if (client.world != null && client.options.getParticles().getValue() != ParticlesMode.MINIMAL) {
      WISPS.add(payload.holder(), new Wisp(payload)).ifPresent(Wisp::end);
    }
  }

  static void tick() {
    WISPS.removeIf(Wisp::over);
  }

  static void reset() {
    WISPS.clear();
  }

  public static void inHand(final HeldGun gun) {
    if (WISPS.isEmpty() || !inView(gun)) {
      return;
    }
    for (final Wisp wisp : WISPS.all()) {
      if (!wisp.waits()) {
        continue;
      }
      final WispPayload payload = wisp.payload();
      gun.barrel(payload.holder(), payload.mainHand(), payload.barrel())
          .map(barrel -> gun.mode().isFirstPerson() ? inWorld(barrel) : barrel)
          .ifPresent(barrel -> placeFromCamera(wisp, gun.holder(), new Vec3d(barrel)));
    }
  }

  private static boolean inView(final HeldGun gun) {
    return gun.mode().isFirstPerson() || worldDrawsEntities;
  }

  private static Vector3f inWorld(final Vector3f inHand) {
    final Matrix4f handToScreen =
        new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
    return HeldGun.inWorld(inHand, handToScreen, WORLD_TO_SCREEN);
  }

  private static void placeFromCamera(
      final Wisp wisp, final LivingEntity holder, final Vec3d fromCamera) {
    final Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
    place(
        wisp, holder, MuzzlePoints.outOfBlocks(holder, holder.getEyePos(), camera.add(fromCamera)));
  }

  static void draw(final WorldRenderContext context) {
    WORLD_TO_SCREEN.set(context.projectionMatrix()).mul(context.positionMatrix());
    for (final Wisp wisp : WISPS.all()) {
      if (!wisp.waits()) {
        continue;
      }
      final WispPayload payload = wisp.payload();
      if (!(context.world().getEntityById(payload.holder()) instanceof LivingEntity holder)) {
        wisp.end();
      } else if (wisp.floats(OwnView.of(holder))) {
        final Hand hand = payload.mainHand() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        place(wisp, holder, MuzzlePoints.ofShot(holder, hand).seen(OwnView.of(holder)));
      }
    }
  }

  private static void place(final Wisp wisp, final LivingEntity holder, final Vec3d at) {
    final MinecraftClient client = MinecraftClient.getInstance();
    final Runnable spawn =
        () ->
            wisp.place(
                client.particleManager.addParticle(
                    GunParticles.MUZZLE_WISP, at.x, at.y, at.z, 0.0, RISE, 0.0));
    if (holder == client.player) {
      OwnSmoke.during(spawn);
    } else {
      spawn.run();
    }
  }
}
