package com.grahambartley.shared.skills.data;

import com.grahambartley.shared.skills.api.Power;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillBranch;
import com.grahambartley.shared.skills.api.SkillConditions;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.util.Identifier;

public final class SkillDataCheck {

  private record Place(Identifier branch, int column, int row) {}

  private final SkillData data;
  private final Map<Identifier, Skill> skills;
  private final List<String> problems = new ArrayList<>();
  private final List<SkillLine> lines = new ArrayList<>();

  private SkillDataCheck(final SkillData data) {
    this.data = data;
    this.skills = new TreeMap<>(data.skills());
  }

  public static List<String> problems(final SkillData data) {
    final SkillDataCheck check = new SkillDataCheck(data);
    check.trees();
    check.branches();
    final Set<Identifier> looped = check.loops();
    check.skills.forEach((id, skill) -> check.skill(id, skill, looped.contains(id)));
    check.places();
    check.lines();
    return List.copyOf(check.problems);
  }

  private void trees() {
    data.trees()
        .forEach(
            (id, tree) -> {
              if (SkillPool.find(tree.pool()).isEmpty()) {
                problems.add(id + " uses unknown pool " + tree.pool());
              }
              tree.condition()
                  .filter(condition -> !SkillConditions.isRegistered(condition))
                  .ifPresent(
                      condition -> problems.add(id + " uses unknown condition " + condition));
            });
  }

  private void branches() {
    new TreeMap<>(data.branches())
        .forEach(
            (id, branch) -> {
              if (data.tree(branch.tree()).isEmpty()) {
                problems.add(id + " is in unknown tree " + branch.tree());
              }
            });
  }

  private Set<Identifier> loops() {
    final Set<Identifier> looped = new HashSet<>();
    for (final Identifier id : skills.keySet()) {
      if (looped.contains(id)) {
        continue;
      }
      final Set<Identifier> needed = allNeededBy(id);
      if (needed.contains(id)) {
        final List<Identifier> loop =
            needed.stream().filter(need -> allNeededBy(need).contains(id)).sorted().toList();
        looped.addAll(loop);
        if (loop.size() == 1) {
          problems.add(id + " needs itself");
        } else {
          problems.add("skills need each other in a loop: " + loop);
        }
      }
    }
    return looped;
  }

  private Set<Identifier> allNeededBy(final Identifier id) {
    final Set<Identifier> needed = new HashSet<>();
    final Deque<Identifier> open = new ArrayDeque<>(skills.get(id).requires());
    while (!open.isEmpty()) {
      final Identifier need = open.pop();
      if (skills.containsKey(need) && needed.add(need)) {
        open.addAll(skills.get(need).requires());
      }
    }
    return needed;
  }

  private void skill(final Identifier id, final Skill skill, final boolean looped) {
    if (data.branchOf(skill).isEmpty()) {
      problems.add(id + " is in unknown branch " + skill.branch());
    }
    skill.power().ifPresent(power -> power(id, power));
    int deepest = -1;
    boolean placeable = !looped;
    for (final Identifier needId : skill.requires()) {
      final Skill need = skills.get(needId);
      if (need == null) {
        problems.add(id + " needs unknown skill " + needId);
        placeable = false;
      } else if (inAnotherTree(skill, need)) {
        problems.add(id + " needs " + needId + " from another tree");
        placeable = false;
      } else if (need.branch().equals(skill.branch())) {
        deepest = Math.max(deepest, need.column());
        if (need.column() < skill.column()) {
          lines.add(new SkillLine(needId, need, id, skill));
        }
      }
    }
    if (placeable && skill.column() != deepest + 1) {
      problems.add(
          id
              + " is in column "
              + skill.column()
              + ", but the skills it needs put it in column "
              + (deepest + 1));
    }
  }

  private void power(final Identifier id, final Power power) {
    if (power.castTicks() > 0 && power.clip().isEmpty()) {
      problems.add(id + " has cast_ticks and no clip");
    }
    if (power.lastTicks() == 0 && power.endSound().isPresent()) {
      problems.add(id + " has an end_sound and no last_ticks");
    }
  }

  private boolean inAnotherTree(final Skill skill, final Skill need) {
    final Optional<Identifier> tree = data.branchOf(skill).map(SkillBranch::tree);
    final Optional<Identifier> neededTree = data.branchOf(need).map(SkillBranch::tree);
    return tree.isPresent() && neededTree.isPresent() && !tree.equals(neededTree);
  }

  private void places() {
    final Map<Place, Identifier> taken = new HashMap<>();
    skills.forEach(
        (id, skill) -> {
          final Identifier other =
              taken.putIfAbsent(new Place(skill.branch(), skill.column(), skill.row()), id);
          if (other != null) {
            problems.add(
                id
                    + " is in the same place as "
                    + other
                    + ": column "
                    + skill.column()
                    + ", row "
                    + skill.row()
                    + " of "
                    + skill.branch());
          }
        });
  }

  private void lines() {
    for (int i = 0; i < lines.size(); i++) {
      final SkillLine line = lines.get(i);
      skills.forEach(
          (id, skill) -> {
            if (line.isBlockedBy(skill)) {
              problems.add(id + " sits on " + line);
            }
          });
      for (final SkillLine other : lines.subList(i + 1, lines.size())) {
        if (line.touches(other)) {
          problems.add(line + " touches " + other);
        }
      }
    }
  }
}
