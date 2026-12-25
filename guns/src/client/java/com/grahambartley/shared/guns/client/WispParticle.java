package com.grahambartley.shared.guns.client;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

final class WispParticle extends SpriteBillboardParticle {

  static final int TICKS = 10;
  static final float NARROWEST = 0.1F;
  static final float WIDEST = 0.25F;
  static final float MOST_OPAQUE = 0.4F;

  WispParticle(
      final ClientWorld world, final Vec3d at, final Vec3d velocity, final SpriteProvider sprites) {
    super(world, at.x, at.y, at.z);
    setVelocity(velocity.x, velocity.y, velocity.z);
    setSprite(sprites);
    maxAge = TICKS - 1;
    collidesWithWorld = false;
  }

  @Override
  public ParticleTextureSheet getType() {
    return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
  }

  @Override
  public float getSize(final float tickDelta) {
    return width(age + tickDelta) / 2.0F;
  }

  @Override
  public void buildGeometry(
      final VertexConsumer vertices, final Camera camera, final float tickDelta) {
    setAlpha(opacity(age + tickDelta));
    super.buildGeometry(vertices, camera, tickDelta);
  }

  static float width(final float age) {
    return NARROWEST + (WIDEST - NARROWEST) * share(age);
  }

  static float opacity(final float age) {
    final float share = share(age);
    return MOST_OPAQUE * (1.0F - share * share);
  }

  private static float share(final float age) {
    return Math.clamp(age / TICKS, 0.0F, 1.0F);
  }
}
