package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.guns.api.Feed;
import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.api.Hands;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;

public record GunSpec(
    Hands hands,
    GunTrigger trigger,
    Feed feed,
    ItemMatch ammo,
    Optional<ItemMatch> charge,
    Optional<ItemMatch> speedloader,
    WaterRule water,
    FailureKind failure,
    List<ReloadStep> steps,
    GunSounds sounds,
    GunStats stats,
    StatChanges crowded,
    Map<String, List<ItemMatch>> modSlots,
    Optional<ItemMatch> repair,
    GunClips clips,
    GunLooks looks) {

  private static final double TWO_HANDED_BASH_DAMAGE = 4.0;

  private static final Codec<GunSpec> FIELDS =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Hands.CODEC.optionalFieldOf("hands", Hands.ONE).forGetter(GunSpec::hands),
                      GunTrigger.CODEC.forGetter(GunSpec::trigger),
                      Feed.CODEC.fieldOf("feed").forGetter(GunSpec::feed),
                      ItemMatch.CODEC.fieldOf("ammo").forGetter(GunSpec::ammo),
                      ItemMatch.CODEC.optionalFieldOf("charge").forGetter(GunSpec::charge),
                      ItemMatch.CODEC
                          .optionalFieldOf("speedloader")
                          .forGetter(GunSpec::speedloader),
                      WaterRule.CODEC
                          .optionalFieldOf("water", WaterRule.NONE)
                          .forGetter(GunSpec::water),
                      FailureKind.CODEC
                          .optionalFieldOf("failure", FailureKind.MISFIRE)
                          .forGetter(GunSpec::failure),
                      ReloadStep.CODEC.listOf().fieldOf("reload_steps").forGetter(GunSpec::steps),
                      GunSounds.CODEC
                          .optionalFieldOf("sounds", GunSounds.NONE)
                          .forGetter(GunSpec::sounds),
                      GunStats.CODEC
                          .optionalFieldOf("stats", GunStats.DEFAULTS)
                          .forGetter(GunSpec::stats),
                      StatChanges.CODEC
                          .optionalFieldOf("crowded", StatChanges.NONE)
                          .forGetter(GunSpec::crowded),
                      Codec.unboundedMap(Codec.STRING, ItemMatch.CODEC.listOf())
                          .optionalFieldOf("mod_slots", Map.of())
                          .forGetter(GunSpec::modSlots),
                      ItemMatch.CODEC.optionalFieldOf("repair").forGetter(GunSpec::repair),
                      GunClips.CODEC
                          .optionalFieldOf("clips", GunClips.NONE)
                          .forGetter(GunSpec::clips),
                      GunLooks.CODEC.forGetter(GunSpec::looks))
                  .apply(instance, GunSpec::new));

  public static final Codec<GunSpec> CODEC = FIELDS.validate(GunSpec::checked);

  public GunSpec {
    steps = List.copyOf(steps);
    modSlots = Map.copyOf(modSlots);
    if (hands == Hands.TWO && !stats.explicit().containsKey(GunStat.BASH_DAMAGE)) {
      stats = stats.with(GunStat.BASH_DAMAGE, TWO_HANDED_BASH_DAMAGE);
    }
  }

  public GunSpec withStats(final GunStats next) {
    return new GunSpec(
        hands,
        trigger,
        feed,
        ammo,
        charge,
        speedloader,
        water,
        failure,
        steps,
        sounds,
        next,
        crowded,
        modSlots,
        repair,
        clips,
        looks);
  }

  public Clip clip(final GunClip clip) {
    return clips.of(clip, hands);
  }

  public Optional<Clip> clip(final ReloadStep step, final GunClip reload) {
    if (step.clip().isPresent() || feed == Feed.MAGAZINE || clips.names(reload)) {
      return step.clip();
    }
    return Optional.of(
        clip(step.action() == StepAction.CHAMBER ? GunClip.CLEAR : GunClip.LOAD_ROUND));
  }

  public GunEffects effects() {
    return looks.effects();
  }

  public FireAction action() {
    return trigger.action();
  }

  public TriggerControls controls() {
    return trigger.controls();
  }

  public boolean takes(final ItemStack mod, final String slot) {
    return modSlots.getOrDefault(slot, List.of()).stream().anyMatch(match -> match.matches(mod));
  }

  public boolean repairedBy(final ItemStack ingredient) {
    return repair.map(match -> match.matches(ingredient)).orElse(false);
  }

  public boolean twoHanded() {
    return hands == Hands.TWO;
  }

  public boolean cycles() {
    return feed != Feed.MUZZLE;
  }

  public boolean racks() {
    return steps.stream().anyMatch(step -> step.action() == StepAction.CHAMBER);
  }

  public boolean racksByHand() {
    return action() == FireAction.PUMP || action() == FireAction.BOLT;
  }

  public boolean keepsCasings() {
    return feed == Feed.BY_HAND && !racks() && !racksByHand();
  }

  private static DataResult<GunSpec> checked(final GunSpec spec) {
    if (spec.steps().isEmpty()) {
      return DataResult.error(() -> "A gun needs at least one reload step");
    }
    if (spec.stats().get(GunStat.SPENT_RANGE) <= spec.stats().get(GunStat.TRUE_RANGE)) {
      return DataResult.error(() -> "A gun's spent range must be beyond its true range");
    }
    if (spec.feed() == Feed.MAGAZINE && !spec.stats().explicit().containsKey(GunStat.CAPACITY)) {
      return DataResult.error(
          () -> "A magazine gun needs a capacity stat, the rounds its magazine holds");
    }
    final StepAction loads =
        switch (spec.feed()) {
          case MUZZLE -> StepAction.SEAT_ROUND;
          case MAGAZINE -> StepAction.SWAP_MAGAZINE;
          case BY_HAND -> StepAction.INSERT_ROUND;
        };
    if (spec.steps().stream().noneMatch(step -> step.action() == loads)) {
      return DataResult.error(
          () -> "A " + spec.feed().asString() + " gun needs a " + loads.asString() + " step");
    }
    return DataResult.success(spec);
  }
}
