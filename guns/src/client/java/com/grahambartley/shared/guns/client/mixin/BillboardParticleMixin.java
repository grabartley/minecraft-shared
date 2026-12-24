package com.grahambartley.shared.guns.client.mixin;

import com.grahambartley.shared.guns.client.OwnSmoke;
import com.grahambartley.shared.guns.client.OwnSmokeParticle;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.LavaEmberParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BillboardParticle.class)
abstract class BillboardParticleMixin extends Particle implements OwnSmokeParticle {

  @Unique private boolean gbGuns$leftOwnGun;

  private BillboardParticleMixin(
      final ClientWorld world, final double x, final double y, final double z) {
    super(world, x, y, z);
  }

  @Shadow
  public abstract float getSize(float tickDelta);

  @Shadow
  public abstract BillboardParticle.Rotator getRotator();

  @Override
  public void gbGuns$leaveOwnGun() {
    gbGuns$leftOwnGun = true;
  }

  @Override
  public boolean gbGuns$leftOwnGun() {
    return gbGuns$leftOwnGun;
  }

  @WrapMethod(method = "buildGeometry")
  private void gbGuns$keepAimClear(
      final VertexConsumer vertices,
      final Camera camera,
      final float tickDelta,
      final Operation<Void> original) {
    if (!gbGuns$leftOwnGun || !gbGuns$inTheWay(camera, tickDelta)) {
      original.call(vertices, camera, tickDelta);
    }
  }

  @Unique
  private boolean gbGuns$inTheWay(final Camera camera, final float tickDelta) {
    if ((Object) this instanceof LavaEmberParticle || !OwnSmoke.aiming()) {
      return false;
    }
    final Quaternionf facing = new Quaternionf();
    getRotator().setRotation(facing, camera, tickDelta);
    final Vec3d at =
        new Vec3d(
            MathHelper.lerp(tickDelta, prevPosX, x),
            MathHelper.lerp(tickDelta, prevPosY, y),
            MathHelper.lerp(tickDelta, prevPosZ, z));
    return OwnSmoke.inTheWay(at.subtract(camera.getPos()).toVector3f(), facing, getSize(tickDelta));
  }
}
