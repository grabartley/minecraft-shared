package com.grahambartley.shared.skills.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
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

  private SkillPool(final Builder builder) {
    this.id = builder.id;
    this.curve = builder.curve;
    this.enabled = builder.enabled;
    this.capped = builder.capped;
    this.revision = builder.revision;
    this.checks = List.copyOf(builder.checks);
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

  @Override
  public String toString() {
    return id.toString();
  }

  public static final class Builder {

    private final Identifier id;
    private final Function<PlayerEntity, PointCurve> curve;
    private final List<LearnCheck> checks = new ArrayList<>();
    private Predicate<PlayerEntity> enabled = player -> true;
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

    public SkillPool register() {
      final SkillPool pool = new SkillPool(this);
      if (POOLS.putIfAbsent(id, pool) != null) {
        throw new IllegalStateException("Skill pool " + id + " is already registered");
      }
      return pool;
    }
  }
}
