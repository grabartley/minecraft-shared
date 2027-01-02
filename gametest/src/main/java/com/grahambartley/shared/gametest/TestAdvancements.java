package com.grahambartley.shared.gametest;

import com.google.common.collect.Iterables;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class TestAdvancements {

  private TestAdvancements() {}

  public static boolean hasEarned(ServerPlayerEntity player, Identifier advancement) {
    return progress(player, advancement).isDone();
  }

  public static int criteriaEarned(ServerPlayerEntity player, Identifier advancement) {
    return Iterables.size(progress(player, advancement).getObtainedCriteria());
  }

  public static float progressBar(ServerPlayerEntity player, Identifier advancement) {
    return progress(player, advancement).getProgressBarPercentage();
  }

  private static AdvancementProgress progress(ServerPlayerEntity player, Identifier id) {
    AdvancementEntry advancement = player.getServer().getAdvancementLoader().get(id);
    if (advancement == null) {
      throw new IllegalArgumentException("No advancement " + id + " is loaded");
    }
    return player.getAdvancementTracker().getProgress(advancement);
  }
}
