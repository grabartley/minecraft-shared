package com.grahambartley.shared.guns.rule;

import com.grahambartley.shared.guns.api.Feed;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;

public final class ReloadPlan {

  private ReloadPlan() {}

  public static boolean fireable(final GunSpec spec, final GunState state) {
    return state.chambered() && !state.jammed() && (spec.cycles() || !state.midReload());
  }

  public static List<ReloadStep> pass(final GunSpec spec, final GunState state) {
    if (spec.feed() == Feed.MUZZLE && fireable(spec, state)) {
      return List.of();
    }
    final List<ReloadStep> pass = new ArrayList<>();
    if (needsCharge(spec, state)) {
      pass.add(ReloadStep.charge(spec.sounds().charge()));
    }
    final List<ReloadStep> steps = applicable(spec, state);
    for (int done = Math.min(state.progress(), steps.size()); done < steps.size(); done++) {
      pass.add(steps.get(done));
    }
    return pass;
  }

  public static List<ReloadStep> applicable(final GunSpec spec, final GunState state) {
    final boolean empty = !state.chambered();
    return spec.steps().stream().filter(step -> empty || !step.onlyWhenChamberEmpty()).toList();
  }

  public static boolean needsCharge(final GunSpec spec, final GunState state) {
    return spec.charge().isPresent() && state.charge() <= 0 && state.progress() == 0;
  }

  public static boolean finishes(
      final ReloadStep step, final GunState before, final GunState after) {
    if (step.name().equals(ReloadStep.CHARGE) || after.progress() != 0) {
      return false;
    }
    return step.action() != StepAction.INSERT_ROUND || before.progress() != after.progress();
  }

  public static boolean loadsChamber(final GunSpec spec, final GunState state) {
    return spec.cycles() && !state.chambered() && !spec.racks();
  }

  public static int insertable(final GunSpec spec, final GunStats stats, final GunState state) {
    return room(stats, state) + (loadsChamber(spec, state) ? 1 : 0);
  }

  public static boolean racks(final GunSpec spec, final GunState state) {
    return spec.racks() && !state.chambered() && !state.feed().isEmpty();
  }

  public static int room(final GunStats stats, final GunState state) {
    return Math.max(0, stats.integer(GunStat.CAPACITY) - Stacks.count(state.feed()));
  }

  public static int stepsLeft(
      final GunSpec spec,
      final GunStats stats,
      final GunState state,
      final int rounds,
      final boolean allAtOnce) {
    final List<ReloadStep> pass = pass(spec, state);
    final boolean oneByOne =
        !allAtOnce && pass.stream().anyMatch(step -> step.action() == StepAction.INSERT_ROUND);
    return pass.size()
        + (oneByOne ? Math.max(0, Math.min(rounds, insertable(spec, stats, state)) - 1) : 0);
  }

  public static int ticksLeft(final int usedTicks, final int stepTicks) {
    return stepTicks - usedTicks % stepTicks;
  }

  public static int totalTicks(final GunStats stats, final boolean chamberEmpty) {
    final int empty = stats.integer(GunStat.EMPTY_RELOAD_TICKS);
    return chamberEmpty && empty > 0 ? empty : stats.integer(GunStat.RELOAD_TICKS);
  }

  public static int stepTicks(final float totalSeconds, final double stretch, final int steps) {
    final double total =
        Math.max(0.0, totalSeconds) * SharedConstants.TICKS_PER_SECOND * Math.max(1.0, stretch);
    return Math.max(1, (int) Math.round(total / Math.max(1, steps)));
  }

  public static float seconds(final int ticks) {
    return ticks / (float) SharedConstants.TICKS_PER_SECOND;
  }

  public static boolean stepEnds(final int usedTicks, final int stepTicks) {
    return usedTicks > 0 && usedTicks % stepTicks == 0;
  }

  public static boolean pausedBy(final boolean reloading, final boolean attacksWithOtherHand) {
    return reloading && attacksWithOtherHand;
  }
}
