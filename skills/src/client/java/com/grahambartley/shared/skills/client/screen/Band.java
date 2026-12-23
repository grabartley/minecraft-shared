package com.grahambartley.shared.skills.client.screen;

import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillTree;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.util.Identifier;

record Band(Identifier id, SkillBranch branch, Map<Identifier, Skill> skills) {

  static List<Band> of(
      final SkillData data, final Identifier pool, final Predicate<SkillTree> open) {
    return data.branches().entrySet().stream()
        .filter(entry -> entry.getValue().learnable())
        .filter(
            entry ->
                data.tree(entry.getValue().tree())
                    .filter(tree -> tree.pool().equals(pool))
                    .filter(open)
                    .isPresent())
        .map(
            entry ->
                new Band(entry.getKey(), entry.getValue(), skillsIn(data.skills(), entry.getKey())))
        .filter(band -> !band.skills.isEmpty())
        .toList();
  }

  static int columns(final List<Band> bands) {
    return bands.stream()
            .flatMap(band -> band.skills.values().stream())
            .mapToInt(Skill::column)
            .max()
            .orElse(0)
        + 1;
  }

  int lanes() {
    return skills.values().stream().mapToInt(Skill::row).max().orElse(0) + 1;
  }

  private static Map<Identifier, Skill> skillsIn(
      final Map<Identifier, Skill> skills, final Identifier branch) {
    final Map<Identifier, Skill> found = new LinkedHashMap<>();
    skills.forEach(
        (id, skill) -> {
          if (skill.branch().equals(branch)) {
            found.put(id, skill);
          }
        });
    return found;
  }
}
