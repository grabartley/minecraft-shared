package com.grahambartley.shared.skills.data;

import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillTree;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.server.MinecraftServer;

public final class SkillRegistries {

  private SkillRegistries() {}

  public static void register() {
    DynamicRegistries.registerSynced(SkillData.TREES, SkillTree.CODEC);
    DynamicRegistries.registerSynced(SkillData.BRANCHES, SkillBranch.CODEC);
    DynamicRegistries.registerSynced(SkillData.SKILLS, Skill.CODEC);
    ServerLifecycleEvents.SERVER_STARTED.register(SkillRegistries::logProblems);
    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(
        (server, resources, success) -> logProblems(server));
  }

  private static void logProblems(final MinecraftServer server) {
    SkillData.of(server.getRegistryManager())
        .problems()
        .forEach(problem -> SkillsModule.LOGGER.error("Skill data: {}", problem));
  }
}
