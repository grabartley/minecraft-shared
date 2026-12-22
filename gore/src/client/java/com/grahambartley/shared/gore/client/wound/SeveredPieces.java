package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.bleed.WoundSite;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.PieceFate;
import com.grahambartley.shared.gore.client.api.WoundLook;
import com.grahambartley.shared.gore.client.blood.WoundBleeds;
import com.grahambartley.shared.gore.particle.DecalSurface;
import java.util.ArrayList;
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

public final class SeveredPieces {

  static final int LIMIT = 24;
  static final double WATCH_RANGE = 64.0;
  static final float SPIN = 24.0F;
  static final long BLOW_TICKS = 10L;

  private record Blow(float yaw, long at) {}

  private static final List<SeveredPiece> PIECES = new ArrayList<>();
  private static final Map<Integer, BodyState> SEEN = new HashMap<>();
  private static final Map<Integer, Blow> BLOWS = new HashMap<>();

  private SeveredPieces() {}

  public static void register() {
    ClientTickEvents.END_WORLD_TICK.register(SeveredPieces::tick);
    WorldRenderEvents.AFTER_ENTITIES.register(SeveredPieceRenderer::render);
    ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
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
      for (final BodyPart part : NewCuts.of(before, body, now)) {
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
    if (!PieceThrow.thrown(
        look.isPresent(),
        living.isInvisible(),
        GoreClientEvents.BODY_HIDDEN.invoker().hidden(living))) {
      return;
    }
    final Optional<PieceModel> model = PieceModels.of(living, part);
    if (model.isEmpty()) {
      return;
    }
    final Random random = world.random;
    final Blow blow = BLOWS.get(living.getId());
    final Vec3d out =
        PieceThrow.velocity(
            blow == null ? Float.NaN : blow.yaw(),
            WoundSite.outward(part, living.bodyYaw),
            living.getVelocity());
    PIECES.add(
        new SeveredPiece(
            model.get(),
            look.get(),
            GoreClientEvents.PIECE_FATE.invoker().fate(living, PieceFate.FADES),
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
      if (PieceEnd.gone(
          life, at.y, world.getBottomY(), !world.getFluidState(BlockPos.ofFloored(at)).isEmpty())) {
        pieces.remove();
        continue;
      }
      if (life.crumbling()) {
        crumble(world, at);
      }
      final Vec3d step = flight.velocity();
      final OptionalDouble floor =
          DecalSurface.floorBelow(world, at.subtract(0.0, rest(piece), 0.0), 2)
              .map(
                  ground ->
                      OptionalDouble.of(
                          PieceEnd.rest(
                              ground.y,
                              piece.model().shape().halfDepth(),
                              piece.model().scale().width())))
              .orElse(OptionalDouble.empty());
      piece.advance(
          flight.step(
              floor,
              solid(world, at.add(step.x, 0.0, 0.0)),
              solid(world, at.add(0.0, step.y + rest(piece), 0.0)),
              solid(world, at.add(0.0, 0.0, step.z))));
    }
  }

  private static double rest(final SeveredPiece piece) {
    return piece.model().shape().halfDepth() * piece.model().scale().width();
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
