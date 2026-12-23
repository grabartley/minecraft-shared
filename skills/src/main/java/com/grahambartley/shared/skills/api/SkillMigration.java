package com.grahambartley.shared.skills.api;

import com.grahambartley.shared.skills.migration.OldSaves;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.util.Identifier;

public final class SkillMigration {

  private SkillMigration() {}

  public static <T> OldSkills<T> adopt(
      final Identifier attachmentId,
      final Codec<T> codec,
      final Function<T, Map<SkillPool, PoolProgress>> convert) {
    return OldSaves.adopt(attachmentId, codec, convert);
  }

  public static <T> OldSkills<T> adoptCooldowns(
      final Identifier attachmentId,
      final Codec<T> codec,
      final Function<T, Map<Identifier, Long>> readyAt) {
    return OldSaves.adoptCooldowns(attachmentId, codec, readyAt);
  }
}
