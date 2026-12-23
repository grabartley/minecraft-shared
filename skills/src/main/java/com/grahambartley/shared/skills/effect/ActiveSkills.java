package com.grahambartley.shared.skills.effect;

import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillRank;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class ActiveSkills {

  private ActiveSkills() {}

  public static Map<Identifier, SkillRank> of(final PlayerEntity player) {
    final Map<Identifier, PoolProgress> progress = SkillProgress.all(player);
    if (progress.isEmpty()) {
      return Map.of();
    }
    final SkillData data = SkillData.of(player.getWorld());
    return of(data, progress, workingTrees(data, progress, player));
  }

  static Map<Identifier, SkillRank> of(
      final SkillData data,
      final Map<Identifier, PoolProgress> progress,
      final Set<Identifier> workingTrees) {
    final Map<Identifier, SkillRank> active = new LinkedHashMap<>();
    progress.forEach(
        (pool, owned) ->
            owned
                .ranks()
                .forEach(
                    (id, rank) ->
                        data.skill(id)
                            .filter(skill -> works(data, skill, pool, workingTrees))
                            .flatMap(skill -> skill.rank(rank))
                            .ifPresent(held -> active.put(id, held))));
    return Collections.unmodifiableMap(active);
  }

  static Set<Identifier> workingTrees(
      final SkillData data,
      final Map<Identifier, PoolProgress> progress,
      final PlayerEntity player) {
    final Set<Identifier> working = new HashSet<>();
    data.trees()
        .forEach(
            (id, tree) -> {
              if (progress.containsKey(tree.pool())
                  && SkillPool.find(tree.pool()).filter(pool -> pool.isEnabled(player)).isPresent()
                  && tree.isOpenTo(player)) {
                working.add(id);
              }
            });
    return working;
  }

  public static List<Double> values(final Collection<SkillRank> active, final Identifier value) {
    return active.stream().map(rank -> rank.values().get(value)).filter(Objects::nonNull).toList();
  }

  private static boolean works(
      final SkillData data,
      final Skill skill,
      final Identifier pool,
      final Set<Identifier> workingTrees) {
    return data.branchOf(skill).filter(branch -> workingTrees.contains(branch.tree())).isPresent()
        && data.treeOf(skill).map(SkillTree::pool).filter(pool::equals).isPresent();
  }
}
