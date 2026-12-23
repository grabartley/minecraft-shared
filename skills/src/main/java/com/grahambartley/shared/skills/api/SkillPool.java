package com.grahambartley.shared.skills.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class SkillPool {

  private static final Map<Identifier, SkillPool> POOLS = new ConcurrentHashMap<>();

  private final Identifier id;
  private final Function<PlayerEntity, PointCurve> curve;
  private final Predicate<PlayerEntity> enabled;
  private final boolean capped;
  private final int revision;
  private final List<LearnCheck> checks;
  private final List<PowerCheck> powerChecks;
  private final List<CooldownCut> cooldownCuts;
  private final BiPredicate<PlayerEntity, Identifier> free;
  private final List<Integer> barOrder;

  private SkillPool(final Builder builder) {
    this.id = builder.id;
    this.curve = builder.curve;
    this.enabled = builder.enabled;
    this.capped = builder.capped;
    this.revision = builder.revision;
    this.checks = List.copyOf(builder.checks);
    this.powerChecks = List.copyOf(builder.powerChecks);
    this.cooldownCuts = List.copyOf(builder.cooldownCuts);
    this.free = builder.free;
    this.barOrder = List.copyOf(builder.barOrder);
  }

  public static Builder builder(final Identifier id, final PointCurve curve) {
    return builder(id, player -> curve);
  }

  public static Builder builder(
      final Identifier id, final Function<PlayerEntity, PointCurve> curve) {
    return new Builder(id, curve);
  }

  public static Optional<SkillPool> find(final Identifier id) {
    return Optional.ofNullable(POOLS.get(id));
  }

  public static List<SkillPool> all() {
    return List.copyOf(POOLS.values());
  }

  public Identifier id() {
    return id;
  }

  public PointCurve curve(final PlayerEntity player) {
    return curve.apply(player);
  }

  public boolean isEnabled(final PlayerEntity player) {
    return enabled.test(player);
  }

  public boolean isCapped() {
    return capped;
  }

  public int revision() {
    return revision;
  }

  public List<LearnCheck> checks() {
    return checks;
  }

  public List<PowerCheck> powerChecks() {
    return powerChecks;
  }

  public List<CooldownCut> cooldownCuts() {
    return cooldownCuts;
  }

  public boolean isFree(final PlayerEntity player, final Identifier skill) {
    return free.test(player, skill);
  }

  public List<Integer> barOrder() {
    return barOrder;
  }

  @Override
  public String toString() {
    return id.toString();
  }

  public static final class Builder {

    private final Identifier id;
    private final Function<PlayerEntity, PointCurve> curve;
    private final List<LearnCheck> checks = new ArrayList<>();
    private final List<PowerCheck> powerChecks = new ArrayList<>();
    private final List<CooldownCut> cooldownCuts = new ArrayList<>();
    private List<Integer> barOrder = PowerBar.DEFAULT_ORDER;
    private Predicate<PlayerEntity> enabled = player -> true;
    private BiPredicate<PlayerEntity, Identifier> free = (player, skill) -> false;
    private boolean capped;
    private int revision;

    private Builder(final Identifier id, final Function<PlayerEntity, PointCurve> curve) {
      this.id = Objects.requireNonNull(id, "id");
      this.curve = Objects.requireNonNull(curve, "curve");
    }

    public Builder enabledWhen(final Predicate<PlayerEntity> condition) {
      this.enabled = Objects.requireNonNull(condition, "condition");
      return this;
    }

    public Builder capped() {
      this.capped = true;
      return this;
    }

    public Builder revision(final int number) {
      this.revision = number;
      return this;
    }

    public Builder check(final LearnCheck check) {
      checks.add(Objects.requireNonNull(check, "check"));
      return this;
    }

    public Builder powerCheck(final PowerCheck check) {
      powerChecks.add(Objects.requireNonNull(check, "check"));
      return this;
    }

    public Builder powerCost(final PowerCost cost) {
      return powerCheck(cost);
    }

    public Builder cooldownCut(final CooldownCut cut) {
      cooldownCuts.add(Objects.requireNonNull(cut, "cut"));
      return this;
    }

    public Builder cooldownCut(final Identifier value) {
      Objects.requireNonNull(value, "value");
      return cooldownCut((player, use) -> PlayerSkills.values(player, value));
    }

    public Builder freeWhen(final BiPredicate<PlayerEntity, Identifier> condition) {
      this.free = Objects.requireNonNull(condition, "condition");
      return this;
    }

    public Builder barOrder(final int... slots) {
      final List<Integer> order = Arrays.stream(slots).boxed().toList();
      if (order.stream().sorted().distinct().toList().equals(PowerBar.IN_ORDER)
          && order.size() == PowerBar.SLOTS) {
        this.barOrder = order;
        return this;
      }
      throw new IllegalArgumentException(
          "A bar order names each of the " + PowerBar.SLOTS + " slots once: " + order);
    }

    public SkillPool register() {
      final SkillPool pool = new SkillPool(this);
      if (POOLS.putIfAbsent(id, pool) != null) {
        throw new IllegalStateException("Skill pool " + id + " is already registered");
      }
      return pool;
    }
  }
}
