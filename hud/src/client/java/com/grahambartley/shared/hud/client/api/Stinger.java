package com.grahambartley.shared.hud.client.api;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;

public record Stinger(
    double seconds,
    Optional<SoundEvent> tune,
    List<Layer> underRibbon,
    Optional<Ribbon> ribbon,
    List<Layer> overRibbon,
    double itemsFrom,
    List<ItemStack> items) {

  public record Layer(FilmStrip strip, double from, double until) {

    public Layer {
      if (!(from < until)) {
        throw new IllegalArgumentException(
            "A layer cannot show from " + from + " until " + until + " seconds");
      }
    }
  }

  public Stinger {
    if (!(seconds > 0.0 && Double.isFinite(seconds))) {
      throw new IllegalArgumentException("A stinger cannot last " + seconds + " seconds");
    }
    if (Double.isNaN(itemsFrom)) {
      throw new IllegalArgumentException("Items need a time to show at");
    }
    underRibbon = List.copyOf(underRibbon);
    overRibbon = List.copyOf(overRibbon);
    items = items.stream().map(ItemStack::copy).toList();
  }

  public static Stinger lasting(final double seconds) {
    return new Stinger(
        seconds, Optional.empty(), List.of(), Optional.empty(), List.of(), 0.0, List.of());
  }

  public Stinger withTune(final SoundEvent sound) {
    return new Stinger(
        seconds, Optional.of(sound), underRibbon, ribbon, overRibbon, itemsFrom, items);
  }

  public Stinger withLayer(final FilmStrip strip, final double from) {
    return withLayer(strip, from, Double.POSITIVE_INFINITY);
  }

  public Stinger withLayer(final FilmStrip strip, final double from, final double until) {
    final Layer layer = new Layer(strip, from, until);
    return ribbon.isEmpty()
        ? new Stinger(seconds, tune, and(underRibbon, layer), ribbon, overRibbon, itemsFrom, items)
        : new Stinger(seconds, tune, underRibbon, ribbon, and(overRibbon, layer), itemsFrom, items);
  }

  public Stinger withRibbon(final Ribbon shown) {
    return new Stinger(
        seconds, tune, underRibbon, Optional.of(shown), overRibbon, itemsFrom, items);
  }

  public Stinger withItems(final List<ItemStack> stacks, final double from) {
    return new Stinger(seconds, tune, underRibbon, ribbon, overRibbon, from, stacks);
  }

  private static List<Layer> and(final List<Layer> layers, final Layer last) {
    return Stream.concat(layers.stream(), Stream.of(last)).toList();
  }
}
