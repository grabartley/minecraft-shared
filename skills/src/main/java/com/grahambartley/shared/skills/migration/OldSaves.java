package com.grahambartley.shared.skills.migration;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.OldSkills;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.effect.SkillModifiers;
import com.grahambartley.shared.skills.power.PlayerCooldowns;
import com.grahambartley.shared.skills.progress.Forgetting;
import com.grahambartley.shared.skills.progress.SkillProgress;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class OldSaves {

  private record OldSave<T>(
      AttachmentType<NbtElement> saved,
      Codec<T> codec,
      Function<ServerPlayerEntity, Function<T, Runnable>> mover)
      implements OldSkills<T> {

    @Override
    public Optional<T> take(final Entity entity) {
      return take(entity, value -> value, value -> {});
    }

    void move(final ServerPlayerEntity player) {
      take(player, mover.apply(player), Runnable::run);
    }

    private <R> Optional<R> take(
        final Entity entity, final Function<T, R> convert, final Consumer<R> keep) {
      final NbtElement old = entity.getAttached(saved);
      if (old == null) {
        return Optional.empty();
      }
      final DataResult<R> read =
          OldSaves.read(codec, convert, entity.getRegistryManager().getOps(NbtOps.INSTANCE), old);
      read.ifSuccess(
              value -> {
                keep.accept(value);
                entity.removeAttached(saved);
              })
          .ifError(
              error ->
                  SkillsModule.LOGGER.error(
                      "Could not read the old skills in {} of {}, so they are kept as they are: {}",
                      saved.identifier(),
                      entity.getNameForScoreboard(),
                      error.message()));
      return read.result();
    }
  }

  private static final Codec<NbtElement> AS_SAVED =
      Codec.PASSTHROUGH.xmap(
          saved -> saved.convert(NbtOps.INSTANCE).getValue(),
          nbt -> new Dynamic<>(NbtOps.INSTANCE, nbt));
  private static final Identifier BEFORE_MODS = SkillsModule.id("before_mods");
  private static final List<OldSave<?>> OLD_SAVES = new CopyOnWriteArrayList<>();

  private OldSaves() {}

  public static void register() {
    ServerPlayConnectionEvents.JOIN.addPhaseOrdering(BEFORE_MODS, Event.DEFAULT_PHASE);
    ServerPlayConnectionEvents.JOIN.register(
        BEFORE_MODS,
        (handler, sender, server) -> {
          OLD_SAVES.forEach(old -> old.move(handler.getPlayer()));
          SkillModifiers.refresh(handler.getPlayer());
          refundOldRevisions(handler.getPlayer());
        });
  }

  public static <T> OldSkills<T> adopt(
      final Identifier attachmentId,
      final Codec<T> codec,
      final Function<T, Map<SkillPool, PoolProgress>> convert) {
    return moveOnJoin(
        attachmentId,
        codec,
        player ->
            old -> {
              final Map<SkillPool, PoolProgress> merged = merge(player, convert.apply(old));
              return () -> SkillProgress.put(player, merged);
            });
  }

  public static <T> OldSkills<T> adoptCooldowns(
      final Identifier attachmentId,
      final Codec<T> codec,
      final Function<T, Map<Identifier, Long>> readyAt) {
    return moveOnJoin(
        attachmentId,
        codec,
        player ->
            old -> {
              final Map<Identifier, Long> converted = Map.copyOf(readyAt.apply(old));
              return () -> PlayerCooldowns.adopt(player, converted);
            });
  }

  private static <T> OldSkills<T> moveOnJoin(
      final Identifier attachmentId,
      final Codec<T> codec,
      final Function<ServerPlayerEntity, Function<T, Runnable>> mover) {
    final AttachmentType<NbtElement> saved =
        AttachmentRegistry.create(
            attachmentId, builder -> builder.persistent(AS_SAVED).copyOnDeath());
    final OldSave<T> old = new OldSave<>(saved, codec, mover);
    OLD_SAVES.add(old);
    return old;
  }

  static <T, R> DataResult<R> read(
      final Codec<T> codec,
      final Function<T, R> convert,
      final DynamicOps<NbtElement> ops,
      final NbtElement old) {
    try {
      return codec.parse(ops, old).map(convert);
    } catch (final RuntimeException error) {
      return DataResult.error(error::toString);
    }
  }

  private static void refundOldRevisions(final ServerPlayerEntity player) {
    for (final SkillPool pool : SkillPool.all()) {
      final PoolProgress progress = SkillProgress.get(player, pool);
      if (progress.revision() < pool.revision()) {
        Forgetting.save(player, pool, Forgetting.upgrade(progress, pool.revision()));
      }
    }
  }

  private static Map<SkillPool, PoolProgress> merge(
      final ServerPlayerEntity player, final Map<SkillPool, PoolProgress> old) {
    final Map<SkillPool, PoolProgress> merged = new HashMap<>(old);
    merged.replaceAll(
        (pool, progress) ->
            SkillProgress.all(player).containsKey(pool.id())
                ? merge(SkillProgress.get(player, pool), progress)
                : progress);
    return merged;
  }

  static PoolProgress merge(final PoolProgress current, final PoolProgress old) {
    final List<LearnedSkill> learned = new ArrayList<>();
    old.learned().stream()
        .filter(rank -> old.rank(rank.skill()) >= current.rank(rank.skill()))
        .forEach(learned::add);
    current.learned().stream()
        .filter(rank -> current.rank(rank.skill()) > old.rank(rank.skill()))
        .forEach(learned::add);
    final PoolProgress merged =
        old.withEarned(old.earned() + current.earned())
            .withGiven(old.given() + current.given())
            .withExperience(old.experience() + current.experience())
            .withLearned(learned)
            .withNotes(current.notes().withMissingFrom(old.notes()))
            .withRevision(Math.min(old.revision(), current.revision()));
    return current.bar().map(merged::withBar).orElse(merged);
  }
}
