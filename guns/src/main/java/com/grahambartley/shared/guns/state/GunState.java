package com.grahambartley.shared.guns.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

public record GunState(
    int charge,
    ItemStack chamber,
    int progress,
    int wear,
    int sparks,
    boolean jammed,
    boolean soaked,
    ItemStack type,
    List<ItemStack> feed,
    Map<String, ItemStack> mods,
    int spent) {

  public static final int SPARK_WRAP = 255;

  public static final GunState EMPTY =
      new GunState(
          0, ItemStack.EMPTY, 0, 0, 0, false, false, ItemStack.EMPTY, List.of(), Map.of(), 0);

  private static final MapCodec<List<ItemStack>> OLD_MAGAZINE =
      within(
          "magazine", within("components", within("gb_guns:magazine", ItemStack.CODEC.listOf())));

  public static final Codec<GunState> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("charge", 0)
                          .forGetter(GunState::charge),
                      ItemStack.OPTIONAL_CODEC
                          .optionalFieldOf("chamber", ItemStack.EMPTY)
                          .forGetter(GunState::chamber),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("progress", 0)
                          .forGetter(GunState::progress),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("wear", 0)
                          .forGetter(GunState::wear),
                      Codec.intRange(0, SPARK_WRAP)
                          .optionalFieldOf("sparks", 0)
                          .forGetter(GunState::sparks),
                      Codec.BOOL.optionalFieldOf("jammed", false).forGetter(GunState::jammed),
                      Codec.BOOL.optionalFieldOf("soaked", false).forGetter(GunState::soaked),
                      ItemStack.OPTIONAL_CODEC
                          .optionalFieldOf("type", ItemStack.EMPTY)
                          .forGetter(GunState::type),
                      ItemStack.CODEC
                          .listOf()
                          .optionalFieldOf("feed", List.of())
                          .forGetter(GunState::feed),
                      Codec.unboundedMap(Codec.STRING, ItemStack.CODEC)
                          .optionalFieldOf("mods", Map.of())
                          .forGetter(GunState::mods),
                      Codec.intRange(0, Integer.MAX_VALUE)
                          .optionalFieldOf("spent", 0)
                          .forGetter(GunState::spent),
                      OLD_MAGAZINE.forGetter(state -> List.of()))
                  .apply(instance, GunState::loaded));

  public static final PacketCodec<RegistryByteBuf, GunState> PACKET_CODEC =
      PacketCodecs.registryCodec(CODEC);

  public GunState {
    charge = Math.max(0, charge);
    chamber = chamber.copyWithCount(Math.min(1, chamber.getCount()));
    progress = Math.max(0, progress);
    wear = Math.max(0, wear);
    spent = Math.max(0, spent);
    sparks = Math.floorMod(sparks, SPARK_WRAP + 1);
    feed = Stacks.copies(feed);
    type =
        (chamber.isEmpty() ? feed.isEmpty() ? type : Stacks.top(feed) : chamber).copyWithCount(1);
    final TreeMap<String, ItemStack> fitted = new TreeMap<>();
    mods.forEach(
        (slot, mod) -> {
          if (!mod.isEmpty()) {
            fitted.put(slot, mod.copy());
          }
        });
    mods = Collections.unmodifiableMap(fitted);
  }

  private static MapCodec<List<ItemStack>> within(
      final String field, final Codec<List<ItemStack>> inner) {
    return inner.lenientOptionalFieldOf(field, List.of());
  }

  private static MapCodec<List<ItemStack>> within(
      final String field, final MapCodec<List<ItemStack>> inner) {
    return within(field, inner.codec());
  }

  private static GunState loaded(
      final int charge,
      final ItemStack chamber,
      final int progress,
      final int wear,
      final int sparks,
      final boolean jammed,
      final boolean soaked,
      final ItemStack type,
      final List<ItemStack> feed,
      final Map<String, ItemStack> mods,
      final int spent,
      final List<ItemStack> oldMagazine) {
    return new GunState(
        charge,
        chamber,
        progress,
        wear,
        sparks,
        jammed,
        soaked,
        type,
        feed.isEmpty() ? oldMagazine : feed,
        mods,
        spent);
  }

  public boolean chambered() {
    return !chamber.isEmpty();
  }

  public boolean midReload() {
    return progress > 0;
  }

  public GunState withCharge(final int next) {
    return new GunState(
        next, chamber, progress, wear, sparks, jammed, soaked, type, feed, mods, spent);
  }

  public GunState withChamber(final ItemStack next) {
    return new GunState(
        charge, next, progress, wear, sparks, jammed, soaked, type, feed, mods, spent);
  }

  public GunState withProgress(final int next) {
    return new GunState(
        charge, chamber, next, wear, sparks, jammed, soaked, type, feed, mods, spent);
  }

  public GunState withWear(final int next) {
    return new GunState(
        charge, chamber, progress, next, sparks, jammed, soaked, type, feed, mods, spent);
  }

  public GunState withSparks(final int next) {
    return new GunState(
        charge, chamber, progress, wear, next, jammed, soaked, type, feed, mods, spent);
  }

  public GunState sparked() {
    return new GunState(
        charge, chamber, progress, wear, sparks + 1, jammed, soaked, type, feed, mods, spent);
  }

  public GunState withJammed(final boolean next) {
    return new GunState(
        charge, chamber, progress, wear, sparks, next, soaked, type, feed, mods, spent);
  }

  public GunState withSoaked(final boolean next) {
    return new GunState(
        charge, chamber, progress, wear, sparks, jammed, next, type, feed, mods, spent);
  }

  public GunState withFeed(final List<ItemStack> next) {
    return new GunState(
        charge, chamber, progress, wear, sparks, jammed, soaked, type, next, mods, spent);
  }

  public GunState withMods(final Map<String, ItemStack> next) {
    return new GunState(
        charge, chamber, progress, wear, sparks, jammed, soaked, type, feed, next, spent);
  }

  public GunState withSpent(final int next) {
    return new GunState(
        charge, chamber, progress, wear, sparks, jammed, soaked, type, feed, mods, next);
  }

  @Override
  public boolean equals(final Object other) {
    return other instanceof GunState state
        && charge == state.charge
        && progress == state.progress
        && wear == state.wear
        && sparks == state.sparks
        && jammed == state.jammed
        && soaked == state.soaked
        && spent == state.spent
        && ItemStack.areEqual(chamber, state.chamber)
        && ItemStack.areEqual(type, state.type)
        && Stacks.same(feed, state.feed)
        && Stacks.same(mods, state.mods);
  }

  @Override
  public int hashCode() {
    int hash = charge;
    hash = hash * 31 + progress;
    hash = hash * 31 + wear;
    hash = hash * 31 + sparks;
    hash = hash * 31 + spent;
    hash = hash * 31 + Boolean.hashCode(jammed);
    hash = hash * 31 + Boolean.hashCode(soaked);
    hash = hash * 31 + ItemStack.hashCode(chamber);
    hash = hash * 31 + ItemStack.hashCode(type);
    hash = hash * 31 + Stacks.hash(feed);
    return hash * 31 + Stacks.hash(mods);
  }
}
