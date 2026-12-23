package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.learn.LearnSkillPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Identifier;

public final class SkillRequests {

  private SkillRequests() {}

  public static void learn(final Identifier skill, final int rank) {
    ClientPlayNetworking.send(new LearnSkillPayload(skill, rank));
  }
}
