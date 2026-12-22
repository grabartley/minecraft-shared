package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.GunSounds;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class GunNoise {

  static final float LOWEST_PITCH = 0.9F;
  static final float PITCH_SPREAD = 0.2F;

  private GunNoise() {}

  public static float variedPitch(final Random random) {
    return LOWEST_PITCH + random.nextFloat() * PITCH_SPREAD;
  }

  public static void play(final Entity source, final Optional<Identifier> sound) {
    play(source, source.getPos(), sound, 0.0);
  }

  public static void byHand(final PlayerEntity player, final Optional<Identifier> sound) {
    sound.ifPresent(
        id -> player.playSound(event(id, 0.0), 1.0F, variedPitch(player.getWorld().getRandom())));
  }

  public static void play(
      final Entity source, final Vec3d at, final Optional<Identifier> sound, final double heardAt) {
    sound.ifPresent(
        id ->
            source
                .getWorld()
                .playSound(
                    null,
                    at.x,
                    at.y,
                    at.z,
                    event(id, heardAt),
                    SoundCategory.PLAYERS,
                    1.0F,
                    variedPitch(source.getWorld().getRandom())));
  }

  public static void shot(
      final Entity shooter, final Vec3d at, final GunSounds sounds, final GunStats stats) {
    final double heardAt = stats.get(GunStat.HEARD_AT);
    final boolean suppressed = stats.flag(GunStat.SUPPRESSED);
    final Optional<Identifier> near = nearShot(sounds, suppressed);
    final Optional<Identifier> far = farShot(sounds, suppressed);
    if (far.isEmpty() || near.isEmpty() || !(shooter.getWorld() instanceof ServerWorld world)) {
      play(shooter, at, near, heardAt);
      return;
    }
    final float pitch = variedPitch(world.getRandom());
    final long seed = world.getRandom().nextLong();
    for (final ServerPlayerEntity listener : world.getPlayers()) {
      final double distance = listener.getPos().distanceTo(at);
      if (distance > heardAt) {
        continue;
      }
      final double farShare = farShare(distance, heardAt);
      send(listener, near.get(), at, heardAt, 1.0 - farShare, pitch, seed);
      send(listener, far.get(), at, heardAt, farShare, pitch, seed);
    }
  }

  static Optional<Identifier> nearShot(final GunSounds sounds, final boolean suppressed) {
    return suppressed ? sounds.suppressedShot().or(sounds::shot) : sounds.shot();
  }

  static Optional<Identifier> farShot(final GunSounds sounds, final boolean suppressed) {
    return suppressed ? Optional.empty() : sounds.farShot();
  }

  static double farShare(final double distance, final double heardAt) {
    return heardAt <= 0.0 ? 0.0 : Math.clamp(distance / heardAt, 0.0, 1.0);
  }

  private static void send(
      final ServerPlayerEntity listener,
      final Identifier sound,
      final Vec3d at,
      final double heardAt,
      final double volume,
      final float pitch,
      final long seed) {
    if (volume <= 0.0) {
      return;
    }
    listener.networkHandler.sendPacket(
        new PlaySoundS2CPacket(
            RegistryEntry.of(event(sound, heardAt)),
            SoundCategory.PLAYERS,
            at.x,
            at.y,
            at.z,
            (float) volume,
            pitch,
            seed));
  }

  static SoundEvent event(final Identifier id, final double heardAt) {
    return heardAt > 0.0 ? SoundEvent.of(id, (float) heardAt) : SoundEvent.of(id);
  }
}
