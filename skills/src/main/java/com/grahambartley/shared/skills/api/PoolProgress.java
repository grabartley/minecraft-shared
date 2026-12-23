package com.grahambartley.shared.skills.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class PoolProgress {

  public static final int MAX_POINTS = 100_000;

  public static final PoolProgress EMPTY =
      new PoolProgress(0, 0, 0.0, List.of(), Optional.empty(), ExtraData.EMPTY, 0);

  public static final Codec<PoolProgress> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.INT.lenientOptionalFieldOf("earned", 0).forGetter(PoolProgress::earned),
                      Codec.INT.lenientOptionalFieldOf("given", 0).forGetter(PoolProgress::given),
                      Codec.DOUBLE
                          .lenientOptionalFieldOf("experience", 0.0)
                          .forGetter(PoolProgress::experience),
                      LearnedSkill.CODEC
                          .listOf()
                          .lenientOptionalFieldOf("learned", List.of())
                          .forGetter(PoolProgress::learned),
                      PowerBar.CODEC.lenientOptionalFieldOf("bar").forGetter(PoolProgress::bar),
                      ExtraData.SAVED_CODEC
                          .lenientOptionalFieldOf("notes", ExtraData.EMPTY)
                          .forGetter(PoolProgress::notes),
                      Codec.INT
                          .lenientOptionalFieldOf("revision", 0)
                          .forGetter(PoolProgress::revision))
                  .apply(instance, PoolProgress::new));

  private final int earned;
  private final int given;
  private final double experience;
  private final List<LearnedSkill> learned;
  private final Optional<PowerBar> bar;
  private final ExtraData notes;
  private final int revision;
  private final Map<Identifier, Integer> ranks;
  private final int spent;

  private PoolProgress(
      final int earned,
      final int given,
      final double experience,
      final List<LearnedSkill> learned,
      final Optional<PowerBar> bar,
      final ExtraData notes,
      final int revision) {
    this.earned = Math.clamp(earned, 0, MAX_POINTS);
    this.given = Math.clamp(given, 0, MAX_POINTS);
    this.experience = Double.isFinite(experience) ? Math.max(0.0, experience) : 0.0;
    this.learned = List.copyOf(learned);
    this.bar = bar;
    this.notes = notes;
    this.revision = revision;
    final Map<Identifier, Integer> counted = new LinkedHashMap<>();
    this.learned.forEach(rank -> counted.merge(rank.skill(), 1, Integer::sum));
    this.ranks = Collections.unmodifiableMap(counted);
    this.spent = this.learned.stream().mapToInt(LearnedSkill::paid).sum();
  }

  public int earned() {
    return earned;
  }

  public int given() {
    return given;
  }

  public double experience() {
    return experience;
  }

  public List<LearnedSkill> learned() {
    return learned;
  }

  public Map<Identifier, Integer> ranks() {
    return ranks;
  }

  public int rank(final Identifier skill) {
    return ranks.getOrDefault(skill, 0);
  }

  public boolean owns(final Identifier skill) {
    return ranks.containsKey(skill);
  }

  public int spent() {
    return spent;
  }

  public int free() {
    return Math.max(0, earned + given - spent);
  }

  public Optional<PowerBar> bar() {
    return bar;
  }

  public ExtraData notes() {
    return notes;
  }

  public int revision() {
    return revision;
  }

  public PoolProgress withEarned(final int points) {
    return new PoolProgress(points, given, experience, learned, bar, notes, revision);
  }

  public PoolProgress withGiven(final int points) {
    return new PoolProgress(earned, points, experience, learned, bar, notes, revision);
  }

  public PoolProgress withExperience(final double amount) {
    return new PoolProgress(earned, given, amount, learned, bar, notes, revision);
  }

  public PoolProgress withLearned(final List<LearnedSkill> skills) {
    return new PoolProgress(earned, given, experience, skills, bar, notes, revision);
  }

  public PoolProgress withBar(final PowerBar powers) {
    return new PoolProgress(
        earned, given, experience, learned, Optional.of(powers), notes, revision);
  }

  public PoolProgress withNotes(final ExtraData kept) {
    return new PoolProgress(earned, given, experience, learned, bar, kept, revision);
  }

  public <T> PoolProgress withNote(final DataKey<T> key, final T value) {
    return withNotes(notes.with(key, value));
  }

  public PoolProgress withRevision(final int number) {
    return new PoolProgress(earned, given, experience, learned, bar, notes, number);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof final PoolProgress progress
        && earned == progress.earned
        && given == progress.given
        && Double.compare(experience, progress.experience) == 0
        && revision == progress.revision
        && learned.equals(progress.learned)
        && bar.equals(progress.bar)
        && notes.equals(progress.notes);
  }

  @Override
  public int hashCode() {
    return Objects.hash(earned, given, experience, learned, bar, notes, revision);
  }

  @Override
  public String toString() {
    return "PoolProgress[earned="
        + earned
        + ", given="
        + given
        + ", experience="
        + experience
        + ", learned="
        + learned
        + ", bar="
        + bar
        + ", notes="
        + notes
        + ", revision="
        + revision
        + "]";
  }
}
