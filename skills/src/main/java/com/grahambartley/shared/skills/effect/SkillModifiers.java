package com.grahambartley.shared.skills.effect;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillModifier;
import com.grahambartley.shared.skills.api.SkillRank;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillModifiers {

  private record Applied(
      Map<Identifier, PoolProgress> progress,
      Set<Identifier> trees,
      Map<Identifier, SkillModifier> modifiers) {}

  private static final AttachmentType<Applied> APPLIED =
      AttachmentRegistry.create(SkillsModule.id("applied"));
  private static final Identifier AFTER_COPY = SkillsModule.id("after_copy");

  private SkillModifiers() {}

  public static void register() {
    ServerTickEvents.END_SERVER_TICK.register(
        server -> server.getPlayerManager().getPlayerList().forEach(SkillModifiers::refresh));
    ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_COPY);
    ServerPlayerEvents.AFTER_RESPAWN.register(AFTER_COPY, SkillModifiers::respawned);
  }

  public static void refresh(final ServerPlayerEntity player) {
    final Map<Identifier, PoolProgress> progress = SkillProgress.all(player);
    final SkillData data = SkillData.of(player.getWorld());
    final Set<Identifier> trees = ActiveSkills.workingTrees(data, progress, player);
    final Applied last = player.getAttached(APPLIED);
    if (last != null && last.progress() == progress && last.trees().equals(trees)) {
      return;
    }
    final Map<Identifier, SkillModifier> wanted = wanted(ActiveSkills.of(data, progress, trees));
    player.setAttached(APPLIED, new Applied(progress, trees, wanted));
    if (last == null || !last.modifiers().equals(wanted)) {
      apply(player, wanted);
    }
  }

  static Map<Identifier, SkillModifier> wanted(final Map<Identifier, SkillRank> active) {
    final Map<Identifier, SkillModifier> wanted = new HashMap<>();
    active.forEach(
        (skill, rank) -> {
          for (int i = 0; i < rank.attributes().size(); i++) {
            wanted.put(
                SkillsModule.id(skill.getNamespace() + "/" + skill.getPath() + "/" + i),
                rank.attributes().get(i));
          }
        });
    return wanted;
  }

  private static void apply(
      final ServerPlayerEntity player, final Map<Identifier, SkillModifier> wanted) {
    Registries.ATTRIBUTE
        .streamEntries()
        .forEach(
            attribute -> {
              final EntityAttributeInstance instance = player.getAttributeInstance(attribute);
              if (instance == null) {
                return;
              }
              for (final EntityAttributeModifier held : List.copyOf(instance.getModifiers())) {
                final SkillModifier kept = wanted.get(held.id());
                if (held.id().getNamespace().equals(SkillsModule.MOD_ID)
                    && (kept == null || !kept.attribute().equals(attribute))) {
                  instance.removeModifier(held.id());
                }
              }
            });
    wanted.forEach(
        (id, modifier) -> {
          final EntityAttributeInstance instance =
              player.getAttributeInstance(modifier.attribute());
          if (instance != null) {
            instance.overwritePersistentModifier(
                new EntityAttributeModifier(id, modifier.amount(), modifier.operation()));
          }
        });
  }

  private static void respawned(
      final ServerPlayerEntity old, final ServerPlayerEntity player, final boolean alive) {
    final float maxBefore = player.getMaxHealth();
    final boolean full = player.getHealth() >= maxBefore;
    player.removeAttached(APPLIED);
    refresh(player);
    if (full && player.getMaxHealth() > maxBefore) {
      player.setHealth(alive ? old.getHealth() : player.getMaxHealth());
    }
  }
}
