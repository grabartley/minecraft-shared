package com.grahambartley.shared.guns.client;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

final class WispParticle extends SpriteBillboardParticle {

  WispParticle(
      final ClientWorld world, final Vec3d at, final Vec3d velocity, final SpriteProvider sprites) {
    super(world, at.x, at.y, at.z);
    setVelocity(velocity.x, velocity.y, velocity.z);
    setSprite(sprites);
    maxAge = WispCurve.TICKS - 1;
    collidesWithWorld = false;
  }

  @Override
  public ParticleTextureSheet getType() {
    return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
  }

  @Override
  public float getSize(final float tickDelta) {
    return WispCurve.width(age + tickDelta) / 2.0F;
  }

  @Override
  public void buildGeometry(
      final VertexConsumer vertices, final Camera camera, final float tickDelta) {
    setAlpha(WispCurve.opacity(age + tickDelta));
    super.buildGeometry(vertices, camera, tickDelta);
  }
}
