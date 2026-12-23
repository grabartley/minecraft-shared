package com.grahambartley.shared.skills.client.api;

import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.bar.PlacePowerPayload;
import com.grahambartley.shared.skills.learn.LearnSkillPayload;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Identifier;

public final class SkillRequests {

  private SkillRequests() {}

  public static void learn(final Identifier skill, final int rank) {
    ClientPlayNetworking.send(new LearnSkillPayload(skill, rank));
  }

  public static void placePower(final SkillPool pool, final int slot, final Identifier skill) {
    ClientPlayNetworking.send(new PlacePowerPayload(pool.id(), slot, Optional.of(skill)));
  }

  public static void clearSlot(final SkillPool pool, final int slot) {
    ClientPlayNetworking.send(new PlacePowerPayload(pool.id(), slot, Optional.empty()));
  }
}
