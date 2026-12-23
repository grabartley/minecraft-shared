package com.grahambartley.shared.skills.bar;

import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.player.PlayerEntity;

public final class BarPages {

  private BarPages() {}

  public static List<SkillPool> of(final PlayerEntity player) {
    return of(
        SkillData.of(player.getWorld()),
        SkillPool.all().stream().filter(pool -> pool.isEnabled(player)).toList(),
        tree -> tree.isOpenTo(player));
  }

  static List<SkillPool> of(
      final SkillData data, final List<SkillPool> pools, final Predicate<SkillTree> open) {
    return pools.stream()
        .filter(pool -> hasPowers(data, pool, open))
        .sorted(Comparator.comparing(pool -> pool.id().toString()))
        .toList();
  }

  private static boolean hasPowers(
      final SkillData data, final SkillPool pool, final Predicate<SkillTree> open) {
    return data.skills().values().stream()
        .anyMatch(
            skill ->
                PowerBars.isPower(data, pool, skill)
                    && data.treeOf(skill).filter(open).isPresent());
  }
}
