package com.grahambartley.shared.skills.progress;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.bar.PowerBars;
import com.grahambartley.shared.skills.effect.SkillModifiers;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillProgress {

  static final Codec<Map<Identifier, PoolProgress>> CODEC =
      Codec.unboundedMap(Identifier.CODEC, PoolProgress.CODEC);

  private static final AttachmentType<Map<Identifier, PoolProgress>> TYPE =
      AttachmentRegistry.create(
          SkillsModule.id("progress"),
          builder ->
              builder
                  .persistent(CODEC)
                  .copyOnDeath()
                  .syncWith(
                      PacketCodecs.codec(CODEC).cast(), AttachmentSyncPredicate.targetOnly()));

  private SkillProgress() {}

  public static void register() {}

  public static Map<Identifier, PoolProgress> all(final PlayerEntity player) {
    return player.getAttachedOrElse(TYPE, Map.of());
  }

  public static PoolProgress get(final PlayerEntity player, final SkillPool pool) {
    final PoolProgress saved = all(player).get(pool.id());
    return saved == null ? PoolProgress.EMPTY.withRevision(pool.revision()) : saved;
  }

  public static void save(
      final ServerPlayerEntity player, final SkillPool pool, final PoolProgress progress) {
    final PoolProgress before = get(player, pool);
    final PoolProgress next =
        PowerBars.withNewPowers(SkillData.of(player.getWorld()), pool, before, progress);
    if (next.equals(before)) {
      return;
    }
    put(player, Map.of(pool, next));
    SkillModifiers.refresh(player);
  }

  public static void put(
      final ServerPlayerEntity player, final Map<SkillPool, PoolProgress> changed) {
    final Map<Identifier, PoolProgress> next = new HashMap<>(all(player));
    changed.forEach((pool, progress) -> next.put(pool.id(), progress));
    player.setAttached(TYPE, Map.copyOf(next));
  }
}
