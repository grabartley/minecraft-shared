package com.grahambartley.shared.gore.client.particle;

import com.grahambartley.shared.gore.particle.DecalFootprint;
import java.util.OptionalDouble;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public abstract class FlatDecalParticle extends SpriteBillboardParticle
    implements LiveDecals.PlacedDecal<FlatDecalParticle> {

  protected record Shapes(int count) {

    public Shapes {
      if (count < 1) {
        throw new IllegalArgumentException("a decal needs at least one shape");
      }
    }

    int rim(final int roll) {
      return Math.floorMod(roll, count);
    }

    int body(final int roll) {
      return rim(roll) + count;
    }

    int lastSprite() {
      return count * 2 - 1;
    }
  }

  record Retirement(int maxAge, int fadeTicks) {}

  static final int LIMIT = 600;
  static final int CEILING = LIMIT + LIMIT / 4;
  static final int RECHECK_TICKS = 5;

  static final int FRESH_TICKS = 600;
  static final int DRYING_TICKS = 1200;
  static final int RETIRE_FADE_TICKS = 60;

  static final float DISCARD_BELOW = 0.1F;
  static final float FAINTEST_PIXEL = 0.25F;
  static final float CUTOFF = DISCARD_BELOW * 1.02F;
  static final float PAST_SOLID = 1.06F;

  static final double ANCHOR = 0.004;
  static final double RIM_DRY = 0.008;
  static final double RIM_WET = 0.012;
  static final double BODY_DRY = 0.018;
  static final double BODY_WET = 0.028;

  static final double REACH_SHARE = 0.6;
  static final double GROWTH_SHARE = 0.5;
  static final double LARGEST_HALF_SIZE = 1.0;
  static final double SAME_PLANE = 1.0e-3;

  private static final LiveDecals<FlatDecalParticle> LIVE = new LiveDecals<>(LIMIT, CEILING);

  public static void dropAll() {
    LIVE.dropAll();
  }

  private final Vec3d contact;
  private final Direction face;
  private final float spin;
  private final int recheckPhase;
  private final Quaternionf facing;
  private final Quaternionf backFacing;
  private final Sprite rimSprite;
  private final Sprite bodySprite;
  private int fadeTicks;
  private boolean retiring;

  protected FlatDecalParticle(
      final ClientWorld world,
      final Vec3d contact,
      final Direction face,
      final SpriteProvider sprites,
      final Shapes shapes,
      final int fadeTicks) {
    super(
        world,
        contact.x + face.getOffsetX() * ANCHOR,
        contact.y + face.getOffsetY() * ANCHOR,
        contact.z + face.getOffsetZ() * ANCHOR);
    this.contact = contact;
    this.face = face;
    this.fadeTicks = fadeTicks;
    this.gravityStrength = 0.0F;
    this.velocityX = 0.0;
    this.velocityY = 0.0;
    this.velocityZ = 0.0;
    this.spin = random.nextFloat() * (float) Math.PI * 2.0F;
    this.recheckPhase = recheckPhase(random.nextInt());
    this.facing =
        new Quaternionf()
            .rotationTo(0.0F, 0.0F, 1.0F, face.getOffsetX(), face.getOffsetY(), face.getOffsetZ())
            .rotateZ(spin);
    this.backFacing = new Quaternionf(facing).rotateY((float) Math.PI);
    final int roll = random.nextInt();
    this.rimSprite = sprites.getSprite(shapes.rim(roll), shapes.lastSprite());
    this.bodySprite = sprites.getSprite(shapes.body(roll), shapes.lastSprite());
    setSprite(rimSprite);
  }

  public static void register() {
    ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> LIVE.clear());
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.world == null) {
            LIVE.clear();
          }
        });
  }

  protected void aged() {}

  public static void place(final ParticleManager particles, final FlatDecalParticle decal) {
    if (decal.settle() && LIVE.place(decal)) {
      particles.addParticle(decal);
    }
  }

  private boolean settle() {
    final OptionalDouble fitted = DecalFootprint.fittedHalfSize(world, contact, face, scale, spin);
    fitted.ifPresent(halfSize -> scale = (float) halfSize);
    return fitted.isPresent();
  }

  @Override
  public boolean gone() {
    return !isAlive() || world != MinecraftClient.getInstance().world;
  }

  @Override
  public boolean retiring() {
    return retiring;
  }

  @Override
  public void retire() {
    retiring = true;
    final Retirement retirement = retired(maxAge, age, fadeTicks);
    maxAge = retirement.maxAge();
    fadeTicks = retirement.fadeTicks();
  }

  @Override
  public void dropNow() {
    markDead();
  }

  @Override
  public boolean absorbs(final FlatDecalParticle incoming) {
    return incoming.getClass() == getClass()
        && joins(face, contact, scale, wetness(age), incoming.face, incoming.contact);
  }

  @Override
  public void absorb(final FlatDecalParticle incoming) {
    DecalFootprint.fittedHalfSize(world, contact, face, grown(scale, incoming.scale), spin)
        .ifPresent(halfSize -> scale = (float) Math.max(scale, halfSize));
    maxAge = joinedLife(maxAge, age, incoming.maxAge);
    age = 0;
    refresh();
  }

  @Override
  public void tick() {
    prevPosX = x;
    prevPosY = y;
    prevPosZ = z;
    if (age++ >= maxAge || !stillHeld()) {
      markDead();
      return;
    }
    refresh();
  }

  protected final void refresh() {
    alpha = fadedAlpha(age, maxAge, fadeTicks);
    aged();
  }

  private boolean stillHeld() {
    return !recheckDue(age, recheckPhase)
        || DecalFootprint.holds(world, contact, face, DecalFootprint.halfExtent(scale, spin));
  }

  @Override
  public void buildGeometry(
      final VertexConsumer vertexConsumer, final Camera camera, final float tickDelta) {
    final Vec3d camera3d = camera.getPos();
    final float wetness = wetness(age);
    layer(vertexConsumer, camera3d, rimSprite, rimLift(wetness), tickDelta);
    layer(vertexConsumer, camera3d, bodySprite, bodyLift(wetness), tickDelta);
    setSprite(rimSprite);
  }

  private void layer(
      final VertexConsumer vertexConsumer,
      final Vec3d camera,
      final Sprite layerSprite,
      final double lift,
      final float tickDelta) {
    setSprite(layerSprite);
    final float relX = (float) (contact.x + face.getOffsetX() * lift - camera.x);
    final float relY = (float) (contact.y + face.getOffsetY() * lift - camera.y);
    final float relZ = (float) (contact.z + face.getOffsetZ() * lift - camera.z);
    method_60374(vertexConsumer, facing, relX, relY, relZ, tickDelta);
    method_60374(vertexConsumer, backFacing, relX, relY, relZ, tickDelta);
  }

  @Override
  public ParticleTextureSheet getType() {
    return ParticleTextureSheet.PARTICLE_SHEET_OPAQUE;
  }

  protected static float wetness(final int age) {
    final int drying = age - FRESH_TICKS;
    if (drying <= 0) {
      return 1.0F;
    }
    return Math.max(0.0F, 1.0F - drying / (float) DRYING_TICKS);
  }

  static float fadedAlpha(final int age, final int maxAge, final int fadeTicks) {
    final int fadeFrom = maxAge - Math.max(1, fadeTicks);
    if (age <= fadeFrom) {
      return 1.0F;
    }
    final float progress = Math.min(1.0F, (age - fadeFrom) / (float) Math.max(1, fadeTicks));
    final float faintestKept = FAINTEST_PIXEL + (PAST_SOLID - FAINTEST_PIXEL) * progress;
    return Math.min(1.0F, CUTOFF / faintestKept);
  }

  static Retirement retired(final int maxAge, final int age, final int fadeTicks) {
    final int left = maxAge - age;
    if (left <= RETIRE_FADE_TICKS) {
      return new Retirement(maxAge, fadeTicks);
    }
    final int fade = Math.max(1, fadeTicks);
    final float progress = Math.min(1.0F, Math.max(0.0F, (age - (maxAge - fade)) / (float) fade));
    return new Retirement(
        age + RETIRE_FADE_TICKS, Math.round(RETIRE_FADE_TICKS / (1.0F - progress)));
  }

  static double rimLift(final float wetness) {
    return lift(RIM_DRY, RIM_WET, wetness);
  }

  static double bodyLift(final float wetness) {
    return lift(BODY_DRY, BODY_WET, wetness);
  }

  private static double lift(final double dry, final double wet, final float wetness) {
    return dry + (wet - dry) * Math.min(1.0F, Math.max(0.0F, wetness));
  }

  static boolean joins(
      final Direction face,
      final Vec3d centre,
      final double halfSize,
      final float wetness,
      final Direction incomingFace,
      final Vec3d incoming) {
    if (wetness < 1.0F || face != incomingFace) {
      return false;
    }
    final Direction.Axis normal = face.getAxis();
    final double planeGap =
        Math.abs(centre.getComponentAlongAxis(normal) - incoming.getComponentAlongAxis(normal));
    return planeGap <= SAME_PLANE
        && centre.squaredDistanceTo(incoming) <= square(halfSize * REACH_SHARE);
  }

  static double grown(final double halfSize, final double incomingHalfSize) {
    return Math.min(
        LARGEST_HALF_SIZE,
        Math.max(
            Math.max(halfSize, incomingHalfSize),
            Math.sqrt(square(halfSize) + GROWTH_SHARE * square(incomingHalfSize))));
  }

  private static double square(final double value) {
    return value * value;
  }

  static int joinedLife(final int maxAge, final int age, final int incomingMaxAge) {
    return Math.max(maxAge - age, incomingMaxAge);
  }

  static int recheckPhase(final int roll) {
    return Math.floorMod(roll, RECHECK_TICKS);
  }

  static boolean recheckDue(final int age, final int phase) {
    return Math.floorMod(age + phase, RECHECK_TICKS) == 0;
  }
}
