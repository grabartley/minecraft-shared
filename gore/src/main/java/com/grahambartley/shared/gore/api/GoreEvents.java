package com.grahambartley.shared.gore.api;

import java.util.Optional;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;

public final class GoreEvents {

  public record Severed(
      LivingEntity entity, BodyPart part, BodyState before, BodyState after, boolean replaced) {}

  @FunctionalInterface
  public interface Check {
    boolean test(LivingEntity entity);
  }

  @FunctionalInterface
  public interface Reading {
    Blow read(LivingEntity victim, DamageSource source, Blow blow);
  }

  @FunctionalInterface
  public interface Bleeds {
    TriState bleeds(LivingEntity entity);
  }

  @FunctionalInterface
  public interface BleedTicks {
    int ticks(LivingEntity entity, int ticks);
  }

  @FunctionalInterface
  public interface Cut {
    void cut(Severed severed);
  }

  @FunctionalInterface
  public interface Spraying {
    Optional<Spray> spray(LivingEntity victim, DamageSource source, Optional<Spray> spray);
  }

  public static final Event<Check> STAGGERED = anyTrue();

  public static final Event<Check> MAY_LOSE_PART =
      EventFactory.createArrayBacked(
          Check.class,
          listeners ->
              entity -> {
                for (final Check listener : listeners) {
                  if (!listener.test(entity)) {
                    return false;
                  }
                }
                return true;
              });

  public static final Event<Check> ALOFT = anyTrue();

  public static final Event<Check> CRAWLS = anyTrue();

  public static final Event<Check> BLEED_PULSE = anyTrue();

  public static final Event<Reading> BLOW =
      EventFactory.createArrayBacked(
          Reading.class,
          listeners ->
              (victim, source, blow) -> {
                Blow read = blow;
                for (final Reading listener : listeners) {
                  read = listener.read(victim, source, read);
                }
                return read;
              });

  public static final Event<Bleeds> BLEEDS =
      EventFactory.createArrayBacked(
          Bleeds.class,
          listeners ->
              entity -> {
                for (final Bleeds listener : listeners) {
                  final TriState bleeds = listener.bleeds(entity);
                  if (bleeds != TriState.DEFAULT) {
                    return bleeds;
                  }
                }
                return TriState.DEFAULT;
              });

  public static final Event<BleedTicks> BLEED_TICKS =
      EventFactory.createArrayBacked(
          BleedTicks.class,
          listeners ->
              (entity, ticks) -> {
                int bled = ticks;
                for (final BleedTicks listener : listeners) {
                  bled = listener.ticks(entity, bled);
                }
                return bled;
              });

  public static final Event<Cut> CUT =
      EventFactory.createArrayBacked(
          Cut.class,
          listeners ->
              severed -> {
                for (final Cut listener : listeners) {
                  listener.cut(severed);
                }
              });

  public static final Event<Spraying> SPRAY =
      EventFactory.createArrayBacked(
          Spraying.class,
          listeners ->
              (victim, source, spray) -> {
                Optional<Spray> sprayed = spray;
                for (final Spraying listener : listeners) {
                  sprayed = listener.spray(victim, source, sprayed);
                }
                return sprayed;
              });

  private GoreEvents() {}

  private static Event<Check> anyTrue() {
    return EventFactory.createArrayBacked(
        Check.class,
        listeners ->
            entity -> {
              for (final Check listener : listeners) {
                if (listener.test(entity)) {
                  return true;
                }
              }
              return false;
            });
  }
}
