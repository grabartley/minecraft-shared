package com.grahambartley.shared.gore.client.blood;

import com.grahambartley.shared.gore.api.BodyPart;
import com.grahambartley.shared.gore.api.BodyState;
import com.grahambartley.shared.gore.bleed.GoreSounds;
import com.grahambartley.shared.gore.bleed.WoundSite;
import com.grahambartley.shared.gore.body.BodyAttachment;
import com.grahambartley.shared.gore.client.api.GoreClientEvents;
import com.grahambartley.shared.gore.client.api.GoreLevel;
import com.grahambartley.shared.gore.client.api.GoreOptions;
import com.grahambartley.shared.gore.client.api.SplatterLook;
import com.grahambartley.shared.gore.sever.BodyZoneData;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class WoundBleeds {

  record Pulse(int drops, SplatterLook look) {

    static Pulse of(final GoreLevel gore, final ParticlesMode particles, final long sinceCut) {
      final boolean beats =
          BloodFx.drawn(gore, particles) && sinceCut >= 0 && sinceCut % BEAT_TICKS == 0;
      return new Pulse(
          beats ? BloodFx.share(gore, particles, FULL_DROPS) : 0, SplatterLook.of(gore));
    }
  }

  private record Site(Vec3d at, Vec3d out) {}

  static final int BEAT_TICKS = 16;
  static final int DRIP_TICKS = 40;
  static final int FULL_DROPS = 4;
  static final int DROP_BUDGET = 96;
  static final double DRAW_RANGE = 48.0;
  static final double DRIP_RANGE = 16.0;
  static final float DRIP_VOLUME = 0.5F;
  static final float DRIP_PITCH = 0.7F;
  static final float DRIP_PITCH_SPREAD = 0.1F;
  static final double PULSE_SPEED = 0.12;
  static final double PULSE_JITTER = 0.03;
  static final double PULSE_LIFT = 0.05;

  private static final WoundTrail TRAIL = new WoundTrail();

  private WoundBleeds() {}

  static void register() {
    ClientTickEvents.END_WORLD_TICK.register(WoundBleeds::tick);
  }

  public static Vec3d site(
      final ClientWorld world, final LivingEntity entity, final BodyPart part) {
    return entity
        .getPos()
        .add(
            WoundSite.offset(
                BodyZoneData.zones(world.getRegistryManager()),
                part,
                entity.getWidth(),
                entity.getHeight(),
                entity.bodyYaw,
                upright(entity)));
  }

  private static List<Site> sites(
      final ClientWorld world, final LivingEntity living, final BodyState body, final long now) {
    final List<Site> sites = new ArrayList<>();
    for (final BodyPart part : body.openWounds(now)) {
      sites.add(new Site(site(world, living, part), WoundSite.outward(part, living.bodyYaw)));
    }
    if (body.gashed(now)) {
      sites.add(
          new Site(
              living.getPos().add(WoundSite.gash(living.getHeight(), upright(living))),
              WoundSite.gashOutward(living.bodyYaw)));
    }
    return sites;
  }

  private static boolean upright(final LivingEntity entity) {
    return entity.getPose() == EntityPose.STANDING || entity.getPose() == EntityPose.CROUCHING;
  }

  static boolean shown(
      final boolean invisible, final boolean hidden, final boolean ownFirstPerson) {
    return !invisible && !hidden && !ownFirstPerson;
  }

  static boolean drips(final long sinceCut) {
    return sinceCut > 0 && sinceCut % DRIP_TICKS == 0;
  }

  static int allowed(final int spent, final int drops) {
    return Math.max(0, Math.min(drops, DROP_BUDGET - spent));
  }

  private static void tick(final ClientWorld world) {
    final MinecraftClient client = MinecraftClient.getInstance();
    if (client.isPaused() || client.player == null) {
      return;
    }
    final GoreLevel gore = GoreOptions.level();
    final ParticlesMode particles = client.options.getParticles().getValue();
    final Vec3d eye = client.gameRenderer.getCamera().getPos();
    final long now = world.getTime();
    int spent = 0;
    TRAIL.begin(world);
    for (final Entity entity : world.getEntities()) {
      if (!(entity instanceof LivingEntity living)
          || !living.isAlive()
          || living.squaredDistanceTo(eye) > DRAW_RANGE * DRAW_RANGE) {
        continue;
      }
      final BodyState body = living.getAttached(BodyAttachment.TYPE);
      if (body == null || !body.bleeding(now)) {
        continue;
      }
      final long sinceCut = now - body.pulseFrom();
      if (drips(sinceCut) && living.squaredDistanceTo(eye) <= DRIP_RANGE * DRIP_RANGE) {
        world.playSound(
            living.getX(),
            living.getY(),
            living.getZ(),
            GoreSounds.BLEEDING_DRIP,
            living.getSoundCategory(),
            DRIP_VOLUME,
            DRIP_PITCH + world.random.nextFloat() * DRIP_PITCH_SPREAD,
            false);
      }
      final boolean hidden = GoreClientEvents.BODY_HIDDEN.invoker().hidden(living);
      if (shown(
          living.isInvisible(),
          hidden,
          living == client.player && client.options.getPerspective().isFirstPerson())) {
        spent +=
            pulse(
                client,
                world,
                living,
                sites(world, living, body, now),
                gore,
                particles,
                sinceCut,
                spent);
      }
      if (!living.isInvisible() && !hidden) {
        TRAIL.follow(client, living, gore, particles);
      }
    }
    TRAIL.end();
  }

  private static int pulse(
      final MinecraftClient client,
      final ClientWorld world,
      final LivingEntity living,
      final List<Site> wounds,
      final GoreLevel gore,
      final ParticlesMode particles,
      final long sinceCut,
      final int spent) {
    final Pulse beat = Pulse.of(gore, particles, sinceCut);
    if (beat.drops() == 0) {
      return 0;
    }
    final Random random = world.random;
    int used = 0;
    for (final Site wound : wounds) {
      final int drops = allowed(spent + used, beat.drops());
      final Vec3d at = wound.at();
      final Vec3d out = wound.out().multiply(PULSE_SPEED);
      for (int i = 0; i < drops; i++) {
        BloodParticleFactories.spawnDrop(
            client,
            at,
            out.add(living.getVelocity())
                .add(
                    random.nextGaussian() * PULSE_JITTER,
                    random.nextDouble() * PULSE_LIFT,
                    random.nextGaussian() * PULSE_JITTER),
            beat.look());
      }
      used += drops;
    }
    return used;
  }
}
