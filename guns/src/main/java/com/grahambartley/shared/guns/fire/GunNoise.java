package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSounds;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

public final class GunNoise {

  static final float LOWEST_PITCH = 0.9F;
  static final float PITCH_SPREAD = 0.2F;
  static final double FAR_FROM = 32.0;
  static final int ROOF_WITHIN = 16;
  static final double UNSET_REACH = 16.0;
  static final Identifier SILENCE = Identifier.ofVanilla("intentionally_empty");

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
    if (!(shooter.getWorld() instanceof ServerWorld world)) {
      return;
    }
    final double heardAt = stats.get(GunStat.HEARD_AT);
    final boolean suppressed = stats.flag(GunStat.SUPPRESSED);
    final Optional<Identifier> near = nearShot(sounds, suppressed);
    final Optional<Identifier> far = farShot(sounds, suppressed);
    final Optional<Identifier> echo = echo(sounds, suppressed, enclosed(world, shooter));
    final float pitch = variedPitch(world.getRandom());
    final long seed = world.getRandom().nextLong();
    for (final ServerPlayerEntity listener : world.getPlayers()) {
      final double distance = listener.getPos().distanceTo(at);
      if (distance > reach(heardAt)) {
        continue;
      }
      final double farShare = near.isPresent() && far.isPresent() ? farShare(distance) : 0.0;
      send(listener, near, at, heardAt, 1.0 - farShare, pitch, seed);
      send(listener, echo, at, heardAt, 1.0 - farShare, pitch, seed);
      send(listener, far, at, heardAt, farShare, pitch, seed);
    }
  }

  static void at(
      final ServerWorld world, final Vec3d at, final Identifier sound, final SoundCategory from) {
    if (!silent(sound)) {
      world.playSound(
          null, at.x, at.y, at.z, event(sound, 0.0), from, 1.0F, variedPitch(world.getRandom()));
    }
  }

  static void toPlayer(final ServerPlayerEntity player, final Vec3d at, final Identifier sound) {
    send(
        player,
        Optional.of(sound),
        at,
        0.0,
        1.0,
        variedPitch(player.getRandom()),
        player.getRandom().nextLong());
  }

  public static boolean silent(final Identifier sound) {
    return sound.equals(SILENCE);
  }

  static Optional<Identifier> echo(
      final GunSounds sounds, final boolean suppressed, final boolean enclosed) {
    return suppressed || sounds.shot().isEmpty()
        ? Optional.empty()
        : Optional.of(sounds.feel().echo(enclosed));
  }

  static boolean enclosed(final World world, final Entity shooter) {
    final BlockPos eye = BlockPos.ofFloored(shooter.getEyePos());
    return BlockPos.stream(eye.up(), eye.up(ROOF_WITHIN)).anyMatch(above -> roof(world, above));
  }

  private static boolean roof(final World world, final BlockPos pos) {
    final BlockState state = world.getBlockState(pos);
    return !state.isIn(BlockTags.LEAVES) && !state.getCollisionShape(world, pos).isEmpty();
  }

  static double reach(final double heardAt) {
    return heardAt > 0.0 ? heardAt : UNSET_REACH;
  }

  static Optional<Identifier> nearShot(final GunSounds sounds, final boolean suppressed) {
    return suppressed ? sounds.suppressedShot().or(sounds::shot) : sounds.shot();
  }

  static Optional<Identifier> farShot(final GunSounds sounds, final boolean suppressed) {
    return suppressed ? Optional.empty() : sounds.farShot();
  }

  static double farShare(final double distance) {
    return Math.clamp(distance / FAR_FROM, 0.0, 1.0);
  }

  private static void send(
      final ServerPlayerEntity listener,
      final Optional<Identifier> sound,
      final Vec3d at,
      final double heardAt,
      final double volume,
      final float pitch,
      final long seed) {
    if (volume <= 0.0 || sound.filter(id -> !silent(id)).isEmpty()) {
      return;
    }
    listener.networkHandler.sendPacket(
        new PlaySoundS2CPacket(
            RegistryEntry.of(event(sound.get(), heardAt)),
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
