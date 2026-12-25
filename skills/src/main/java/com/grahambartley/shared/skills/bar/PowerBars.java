package com.grahambartley.shared.skills.bar;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.effect.ActiveSkills;
import com.grahambartley.shared.skills.progress.SkillProgress;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class PowerBars {

  private PowerBars() {}

  public static PowerBar usable(final PlayerEntity player, final SkillPool pool) {
    final Set<Identifier> working = ActiveSkills.of(player).keySet();
    return owned(SkillData.of(player.getWorld()), pool, SkillProgress.get(player, pool))
        .keeping(working::contains);
  }

  public static PowerBar owned(
      final SkillData data, final SkillPool pool, final PoolProgress progress) {
    return saved(data, pool, progress).keeping(id -> isPower(data, pool, id));
  }

  public static PowerBar saved(
      final SkillData data, final SkillPool pool, final PoolProgress progress) {
    return progress
        .bar()
        .map(
            bar ->
                bar.keeping(
                    id ->
                        progress.owns(id) && (data.skill(id).isEmpty() || isPower(data, pool, id))))
        .orElseGet(() -> fill(PowerBar.EMPTY, pool, powers(data, pool, progress)));
  }

  public static PoolProgress withNewPowers(
      final SkillData data,
      final SkillPool pool,
      final PoolProgress before,
      final PoolProgress after) {
    final List<Identifier> learned =
        powers(data, pool, after).stream().filter(id -> !before.owns(id)).toList();
    return learned.isEmpty() ? after : after.withBar(fill(saved(data, pool, after), pool, learned));
  }

  public static boolean isPower(
      final SkillData data, final SkillPool pool, final Identifier skill) {
    return data.skill(skill).filter(found -> isPower(data, pool, found)).isPresent();
  }

  static boolean isPower(final SkillData data, final SkillPool pool, final Skill skill) {
    return skill.power().isPresent()
        && data.treeOf(skill).map(SkillTree::pool).filter(pool.id()::equals).isPresent();
  }

  private static List<Identifier> powers(
      final SkillData data, final SkillPool pool, final PoolProgress progress) {
    return progress.learned().stream()
        .map(LearnedSkill::skill)
        .distinct()
        .filter(id -> isPower(data, pool, id))
        .toList();
  }

  private static PowerBar fill(
      final PowerBar bar, final SkillPool pool, final List<Identifier> powers) {
    PowerBar filled = bar;
    for (final Identifier power : powers) {
      filled = filled.filled(pool.barOrder(), power);
    }
    return filled;
  }

  public static List<SkillPool> pages(final PlayerEntity player) {
    return pages(
        SkillData.of(player.getWorld()),
        SkillPool.all().stream().filter(pool -> pool.isEnabled(player)).toList(),
        tree -> tree.isOpenTo(player));
  }

  static List<SkillPool> pages(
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
            skill -> isPower(data, pool, skill) && data.treeOf(skill).filter(open).isPresent());
  }
}
