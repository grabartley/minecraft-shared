package com.grahambartley.shared.skills.power;

import com.grahambartley.shared.skills.api.CooldownCut;
import com.grahambartley.shared.skills.api.Power;
import com.grahambartley.shared.skills.api.PowerAim;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.PowerCheck;
import com.grahambartley.shared.skills.api.PowerCost;
import com.grahambartley.shared.skills.api.PowerEffect;
import com.grahambartley.shared.skills.api.PowerEnd;
import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.skills.api.PowerUse;
import com.grahambartley.shared.skills.api.Skill;
import com.grahambartley.shared.skills.api.SkillData;
import com.grahambartley.shared.skills.api.SkillEvents;
import com.grahambartley.shared.skills.api.SkillPool;
import com.grahambartley.shared.skills.api.SkillTree;
import com.grahambartley.shared.skills.bar.PowerBars;
import com.grahambartley.shared.skills.effect.ActiveSkills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PowerCasting {

  private record Attempt(
      ServerPlayerEntity player,
      SkillPool pool,
      boolean free,
      PowerUse use,
      List<PowerUse> perEffect,
      List<Optional<Object>> choices) {

    Power power() {
      return use.power();
    }

    Identifier skill() {
      return use.skillId();
    }
  }

  private PowerCasting() {}

  static Optional<PowerRefusal> press(
      final ServerPlayerEntity player,
      final Identifier poolId,
      final int slot,
      final PowerHeading heading) {
    return slot < 0 || slot >= PowerBar.SLOTS
        ? Optional.of(PowerRefusal.UNKNOWN_SLOT)
        : SkillPool.find(poolId)
            .flatMap(pool -> PowerBars.usable(player, pool).get(slot))
            .map(skill -> use(player, skill, heading))
            .orElseGet(() -> Optional.of(PowerRefusal.NOT_ON_BAR));
  }

  public static Optional<PowerRefusal> use(
      final ServerPlayerEntity player, final Identifier skill, final PowerHeading heading) {
    final Optional<Attempt> found =
        attempt(player, skill, heading, HeldChoices.of(player, skill).orElse(List.of()));
    if (found.isEmpty()) {
      return Optional.of(PowerRefusal.NO_POWER);
    }
    final Attempt attempt = found.get();
    final Optional<PowerRefusal> unable = ableToAct(player);
    if (unable.isPresent()) {
      return unable;
    }
    if (Casts.isCasting(player)) {
      return Optional.of(PowerRefusal.BUSY);
    }
    final List<PowerAim> again = again(attempt);
    if (!again.isEmpty()) {
      final Optional<PowerRefusal> refusal = refusal(again);
      if (refusal.isEmpty()) {
        again.forEach(PowerAim::run);
      }
      return refusal;
    }
    return carryOut(attempt, attempt.power().castTicks() == 0);
  }

  static void tick(final ServerPlayerEntity player) {
    Casts.takeDone(player)
        .ifPresent(
            cast ->
                attempt(player, cast.skill(), cast.heading(), cast.choices())
                    .map(PowerCasting::finish)
                    .orElseGet(() -> Optional.of(PowerRefusal.NO_POWER))
                    .ifPresent(refusal -> player.sendMessage(refusal.text(), true)));
  }

  private static Optional<PowerRefusal> finish(final Attempt attempt) {
    return ableToAct(attempt.player()).or(() -> carryOut(attempt, true));
  }

  private static Optional<PowerRefusal> carryOut(final Attempt attempt, final boolean now) {
    final Optional<PowerRefusal> refusal = first(checks(attempt));
    if (refusal.isPresent()) {
      return refusal;
    }
    final List<PowerAim> aims = aims(attempt);
    final Optional<PowerRefusal> aimRefusal = refusal(aims);
    if (aimRefusal.isPresent()) {
      return aimRefusal;
    }
    if (aims.stream().anyMatch(aim -> aim.choice().isPresent())) {
      hold(attempt, aims);
    } else if (now) {
      apply(attempt, aims);
    } else {
      Casts.start(
          attempt.player(),
          new Casts.Cast(
              attempt.skill(),
              attempt.power(),
              attempt.use().heading(),
              attempt.choices(),
              attempt.player().getWorld().getTime() + attempt.power().castTicks()));
    }
    return Optional.empty();
  }

  private static Stream<Supplier<Optional<PowerRefusal>>> checks(final Attempt attempt) {
    final Supplier<Optional<PowerRefusal>> cooledDown =
        () ->
            !attempt.free() && PlayerCooldowns.ticksLeft(attempt.player(), attempt.skill()) > 0
                ? Optional.of(PowerRefusal.COOLING_DOWN)
                : Optional.empty();
    return Stream.concat(
        Stream.of(cooledDown),
        attempt.pool().powerChecks().stream()
            .filter(check -> !(attempt.free() && check instanceof PowerCost))
            .map(check -> () -> check.check(attempt.player(), attempt.use())));
  }

  private static List<PowerAim> aims(final Attempt attempt) {
    final List<PowerEffect> effects = attempt.power().effects();
    final List<PowerAim> aims = new ArrayList<>();
    for (int i = 0; i < effects.size(); i++) {
      aims.add(effects.get(i).aim(attempt.perEffect().get(i)));
    }
    return aims;
  }

  private static List<PowerAim> again(final Attempt attempt) {
    final List<PowerEffect> effects = attempt.power().effects();
    return IntStream.range(0, effects.size())
        .mapToObj(i -> effects.get(i).again(attempt.perEffect().get(i)))
        .flatMap(Optional::stream)
        .toList();
  }

  private static void hold(final Attempt attempt, final List<PowerAim> aims) {
    HeldChoices.hold(
        attempt.player(),
        attempt.skill(),
        HeldChoices.next(aims, attempt.choices()),
        attempt.power().choiceTicks());
    aims.stream()
        .map(PowerAim::prompt)
        .flatMap(Optional::stream)
        .findFirst()
        .ifPresent((final Text prompt) -> attempt.player().sendMessage(prompt, true));
  }

  private static void apply(final Attempt attempt, final List<PowerAim> aims) {
    final ServerPlayerEntity player = attempt.player();
    final Power power = attempt.power();
    final Identifier skill = attempt.skill();
    HeldChoices.drop(player, skill);
    LastingPowers.end(player, skill, PowerEnd.USED_AGAIN);
    if (!attempt.free()) {
      charge(attempt);
    }
    if (power.lastTicks() > 0) {
      LastingPowers.start(player, skill, power);
    }
    if (power.castTicks() == 0) {
      PowerSigns.show(player, power);
    }
    aims.forEach(PowerAim::run);
    if (power.lastTicks() == 0) {
      PowerSigns.startCue(player, skill, power, 0);
    } else if (LastingPowers.isLasting(player, skill)) {
      PowerSigns.startCue(player, skill, power, LastingPowers.ticksLeft(player, skill));
    }
    SkillEvents.POWER_USED.invoker().used(player, attempt.use());
  }

  private static void charge(final Attempt attempt) {
    PlayerCooldowns.start(attempt.player(), attempt.skill(), cooldown(attempt));
    for (final PowerCheck check : attempt.pool().powerChecks()) {
      if (check instanceof final PowerCost cost) {
        cost.take(attempt.player(), attempt.use());
      }
    }
  }

  private static int cooldown(final Attempt attempt) {
    final List<Double> cuts = new ArrayList<>();
    for (final CooldownCut cut : attempt.pool().cooldownCuts()) {
      cuts.addAll(cut.shares(attempt.player(), attempt.use()));
    }
    return Cooldown.shortened(attempt.power().cooldownTicks(), cuts);
  }

  private static Optional<Attempt> attempt(
      final ServerPlayerEntity player,
      final Identifier id,
      final PowerHeading heading,
      final List<Optional<Object>> held) {
    if (!ActiveSkills.of(player).containsKey(id)) {
      return Optional.empty();
    }
    final SkillData data = SkillData.of(player.getWorld());
    final Optional<Skill> skill = data.skill(id);
    final Optional<SkillPool> pool =
        skill.flatMap(data::treeOf).map(SkillTree::pool).flatMap(SkillPool::find);
    return skill
        .flatMap(Skill::power)
        .flatMap(
            power -> {
              final PowerUse use = PowerUse.by(player, id, power).withHeading(heading);
              final int count = power.effects().size();
              final List<Optional<Object>> choices =
                  held.size() == count ? held : Collections.nCopies(count, Optional.empty());
              final List<PowerUse> perEffect =
                  choices.stream().map(choice -> choice.map(use::withChoice).orElse(use)).toList();
              return pool.map(
                  owner ->
                      new Attempt(
                          player, owner, owner.isFree(player, id), use, perEffect, choices));
            });
  }

  static Optional<PowerRefusal> ableToAct(final ServerPlayerEntity player) {
    if (player.isSpectator()) {
      return Optional.of(PowerRefusal.SPECTATOR);
    }
    return player.isAlive() ? Optional.empty() : Optional.of(PowerRefusal.DEAD);
  }

  static Optional<PowerRefusal> first(final Stream<Supplier<Optional<PowerRefusal>>> checks) {
    return checks.map(Supplier::get).flatMap(Optional::stream).findFirst();
  }

  static Optional<PowerRefusal> refusal(final List<PowerAim> aims) {
    return aims.stream().map(PowerAim::refusal).flatMap(Optional::stream).findFirst();
  }
}
