package com.grahambartley.shared.skills;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.bar.BarChanges;
import com.grahambartley.shared.skills.effect.SkillModifiers;
import com.grahambartley.shared.skills.learn.SkillLearning;
import com.grahambartley.shared.skills.migration.OldSaves;
import com.grahambartley.shared.skills.power.Powers;
import com.grahambartley.shared.skills.progress.SkillProgress;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.server.MinecraftServer;

public final class SkillsMod implements ModInitializer {

  @Override
  public void onInitialize() {
    registerData();
    SkillProgress.register();
    SkillModifiers.register();
    SkillLearning.register();
    BarChanges.register();
    Powers.register();
    OldSaves.register();
  }

  private static void registerData() {
    DynamicRegistries.registerSynced(SkillData.TREES, SkillTree.CODEC);
    DynamicRegistries.registerSynced(SkillData.BRANCHES, SkillBranch.CODEC);
    DynamicRegistries.registerSynced(SkillData.SKILLS, Skill.CODEC);
    ServerLifecycleEvents.SERVER_STARTED.register(SkillsMod::logProblems);
    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(
        (server, resources, success) -> logProblems(server));
  }

  private static void logProblems(final MinecraftServer server) {
    SkillData.of(server.getRegistryManager())
        .problems()
        .forEach(problem -> SkillsModule.LOGGER.error("Skill data: {}", problem));
  }
}
