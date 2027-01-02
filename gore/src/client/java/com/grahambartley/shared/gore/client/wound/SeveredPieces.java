package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.api.LimbCondition;
import com.grahambartley.shared.gore.bleed.WoundSite;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.PieceFate;
import com.grahambartley.shared.gore.client.api.WoundLook;
import com.grahambartley.shared.gore.client.blood.BloodFx;
import com.grahambartley.shared.gore.client.blood.WoundBleeds;
import com.grahambartley.shared.gore.particle.DecalSurface;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

public final class SeveredPieces {

  static final int LIMIT = 24;
  static final double WATCH_RANGE = 64.0;
  static final float SPIN = 24.0F;
  static final long BLOW_TICKS = 10L;
  static final long FRESH_TICKS = 10L;
  static final double SPEED = 0.18;
  static final double LIFT = 0.14;
  static final double LOWEST_FALL = 64.0;

  private record Blow(float yaw, long at) {}

  private static final List<SeveredPiece> PIECES = new ArrayList<>();
  private static final Map<Integer, BodyState> SEEN = new HashMap<>();
  private static final Map<Integer, Blow> BLOWS = new HashMap<>();

  private SeveredPieces() {}

  public static void register() {
    ClientTickEvents.END_WORLD_TICK.register(SeveredPieces::tick);
    WorldRenderEvents.AFTER_ENTITIES.register(SeveredPieceRenderer::render);
    ClientPlayConnectionEvents.INIT.register((handler, client) -> clear());
    ClientTickEvents.END_CLIENT_TICK.register(
        client -> {
          if (client.world == null) {
            clear();
          }
        });
  }

  public static void blow(final Entity entity, final float yaw) {
    if (!Float.isNaN(yaw)) {
      BLOWS.put(entity.getId(), new Blow(yaw, entity.getWorld().getTime()));
    }
  }

  static List<SeveredPiece> pieces() {
    return PIECES;
  }

  public static void dropPieces() {
    PIECES.clear();
  }

  private static void clear() {
    PIECES.clear();
    SEEN.clear();
    BLOWS.clear();
  }

  private static void tick(final ClientWorld world) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.isPaused() || client.player == null) {
      return;
    }
    final long now = world.getTime();
    final Vec3d eye = client.gameRenderer.getCamera().getPos();
    final Set<Integer> present = new HashSet<>();
    for (final Entity entity : world.getEntities()) {
      if (!(entity instanceof LivingEntity living)
          || living.squaredDistanceTo(eye) > WATCH_RANGE * WATCH_RANGE) {
        continue;
      }
      final BodyState body = Bodies.state(living);
      final BodyState before = SEEN.get(living.getId());
      if (body.whole()) {
        continue;
      }
      present.add(living.getId());
      for (final BodyPart part : newCuts(before, body, now)) {
        spawn(world, living, part, now);
      }
      SEEN.put(living.getId(), body);
    }
    SEEN.keySet().retainAll(present);
    BLOWS.values().removeIf(blow -> now - blow.at() > BLOW_TICKS);
    advance(world);
  }

  private static void spawn(
      final ClientWorld world, final LivingEntity living, final BodyPart part, final long now) {
    final Optional<WoundLook> look = WoundLooks.ofPiece(GoreOptions.level());
    final PieceFate fate = GoreClientEvents.PIECE_FATE.invoker().fate(living, PieceFate.FADES);
    if (!thrown(
        look.isPresent(),
        living.isInvisible(),
        GoreClientEvents.BODY_HIDDEN.invoker().hidden(living),
        fate)) {
      return;
    }
    final Optional<PieceModel> model = PieceModels.of(living, part);
    if (model.isEmpty()) {
      return;
    }
    final Random random = world.random;
    final Blow blow = BLOWS.get(living.getId());
    final Vec3d out =
        velocity(
            blow == null ? Float.NaN : blow.yaw(),
            WoundSite.outward(part, living.bodyYaw),
            living.getVelocity());
    PIECES.add(
        new SeveredPiece(
            model.get(),
            look.get(),
            fate,
            living.bodyYaw,
            PieceFlight.thrown(
                WoundBleeds.site(world, living, part),
                out,
                (random.nextFloat() - 0.5F) * 2.0F * SPIN,
                (random.nextFloat() - 0.5F) * 2.0F * SPIN)));
    while (PIECES.size() > LIMIT) {
      PIECES.removeFirst();
    }
  }

  private static void advance(final ClientWorld world) {
    final Iterator<SeveredPiece> pieces = PIECES.iterator();
    while (pieces.hasNext()) {
      final SeveredPiece piece = pieces.next();
      final PieceLife life = piece.life();
      final PieceFlight flight = piece.flight();
      final Vec3d at = flight.pos();
      if (gone(
          life, at.y, world.getBottomY(), !world.getFluidState(BlockPos.ofFloored(at)).isEmpty())) {
        pieces.remove();
        continue;
      }
      if (life.crumbling()) {
        crumble(world, at);
      }
      final Vec3d step = flight.velocity();
      final float halfDepth = piece.model().shape().halfDepth();
      final float scale = piece.model().scale().width();
      final OptionalDouble floor =
          DecalSurface.floorBelow(world, at.subtract(0.0, rest(0.0, halfDepth, scale), 0.0), 2)
              .map(ground -> OptionalDouble.of(rest(ground.y, halfDepth, scale)))
              .orElse(OptionalDouble.empty());
      piece.advance(
          flight.step(
              floor,
              solid(world, at.add(step.x, 0.0, 0.0)),
              solid(world, at.add(0.0, rest(step.y, halfDepth, scale), 0.0)),
              solid(world, at.add(0.0, 0.0, step.z))));
    }
  }

  static List<BodyPart> newCuts(
      @Nullable final BodyState before, final BodyState now, final long time) {
    return Arrays.stream(BodyPart.values())
        .filter(now::missing)
        .filter(
            part ->
                before == null
                    ? time - now.parts().get(part).lostAt() <= FRESH_TICKS
                    : before.condition(part) == LimbCondition.WHOLE)
        .toList();
  }

  static boolean thrown(
      final boolean lookShown,
      final boolean invisible,
      final boolean hidden,
      final PieceFate fate) {
    return lookShown && !invisible && !hidden && fate != PieceFate.NONE;
  }

  static Vec3d velocity(final float blowYaw, final Vec3d outward, final Vec3d body) {
    if (!Float.isNaN(blowYaw)) {
      return BloodFx.velocity(blowYaw, SPEED, LIFT).add(body);
    }
    final Vec3d side = new Vec3d(outward.x, 0.0, outward.z);
    final Vec3d flat = side.lengthSquared() < 1.0e-6 ? Vec3d.ZERO : side.normalize();
    return flat.multiply(SPEED).add(0.0, LIFT, 0.0).add(body);
  }

  static boolean gone(
      final PieceLife life, final double y, final int bottomY, final boolean inFluid) {
    return life.over() || inFluid || y < bottomY - LOWEST_FALL;
  }

  static double rest(final double floor, final float halfDepth, final float scale) {
    return floor + halfDepth * scale;
  }

  private static boolean solid(final ClientWorld world, final Vec3d at) {
    final BlockPos pos = BlockPos.ofFloored(at);
    return !world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
  }

  private static void crumble(final ClientWorld world, final Vec3d at) {
    final Random random = world.random;
    world.addParticle(
        ParticleTypes.ASH,
        at.x + random.nextGaussian() * 0.15,
        at.y + random.nextDouble() * 0.2,
        at.z + random.nextGaussian() * 0.15,
        0.0,
        0.0,
        0.0);
    GoreClientEvents.CRUMBLING.invoker().crumble(world, at);
  }
}
