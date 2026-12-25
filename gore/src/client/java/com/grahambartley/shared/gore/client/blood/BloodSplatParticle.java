package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.client.particle.FlatDecalParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class BloodSplatParticle extends FlatDecalParticle {

  private static final Shapes SHAPES = new Shapes(4);
  static final int LIFE_TICKS = 5400;
  static final int LIFE_SPREAD = 1800;
  static final float POOL_LIFE_SHARE = 1.15F;
  static final int FADE_TICKS = 600;
  static final float DARKEST = 0.55F;

  private final SplatterLook look;

  BloodSplatParticle(
      final ClientWorld world,
      final Vec3d contact,
      final Direction face,
      final SpriteProvider sprites,
      final SplatterLook look,
      final boolean pool) {
    super(world, contact, face, sprites, SHAPES, FADE_TICKS);
    this.look = look;
    this.maxAge = life(look.lifeShare(), pool, random.nextFloat());
    this.scale *= (pool ? 4.0F : 1.7F) * (0.8F + random.nextFloat() * 0.6F);
    refresh();
  }

  @Override
  protected void aged() {
    final float[] rgb = look.rgb(shade(age));
    setColor(rgb[0], rgb[1], rgb[2]);
  }

  static int life(final float goreShare, final boolean pool, final float roll) {
    final float share = goreShare * (pool ? POOL_LIFE_SHARE : 1.0F);
    final float clamped = Math.min(1.0F, Math.max(0.0F, roll));
    return Math.max(0, Math.round((LIFE_TICKS + LIFE_SPREAD * clamped) * Math.max(0.0F, share)));
  }

  static float shade(final int age) {
    return DARKEST + (1.0F - DARKEST) * wetness(age);
  }
}
