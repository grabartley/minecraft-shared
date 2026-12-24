package com.grahambartley.shared.guns.client;

import com.grahambartley.shared.guns.fire.GunParticles;
import com.grahambartley.shared.guns.fire.MuzzlePoints;
import com.grahambartley.shared.guns.network.WispPayload;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

public final class MuzzleWisps {

  static final int MOST = 3;
  static final double RISE = 0.03;

  private static final LatestPerHolder<Wisp> WISPS = new LatestPerHolder<>(MOST);
  private static float worldZoom = 1.0F;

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

  public static void inHand(
      final LivingEntity holder,
      final ItemStack stack,
      final ModelTransformationMode mode,
      final boolean leftHanded,
      final MatrixStack matrices) {
    if (!BarrelPoint.held(mode)) {
      return;
    }
    final boolean mainHand = Muzzle.rightArm(holder.getMainArm(), Hand.MAIN_HAND) != leftHanded;
    for (final Wisp wisp : WISPS.all()) {
      final WispPayload payload = wisp.payload();
      if (wisp.waits()
          && payload.holder() == holder.getId()
          && payload.mainHand() == mainHand
          && payload.barrel().isPresent()) {
        final Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        final Vector3f barrel =
            BarrelPoint.onModel(holder, stack, mode, leftHanded, matrices, payload.barrel().get());
        final Vector3f seen =
            mode.isFirstPerson()
                ? BarrelPoint.inWorld(
                    barrel,
                    camera.getHorizontalPlane(),
                    zoom(RenderSystem.getProjectionMatrix().m11()),
                    worldZoom)
                : barrel;
        place(
            wisp,
            holder,
            MuzzlePoints.outOfBlocks(
                holder, holder.getEyePos(), camera.getPos().add(new Vec3d(seen))));
      }
    }
  }

  static void draw(final WorldRenderContext context) {
    worldZoom = zoom(context.projectionMatrix().m11());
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

  private static float zoom(final float projected) {
    return Math.abs(projected);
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
