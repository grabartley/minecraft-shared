package com.grahambartley.shared.guns.data;

import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public record GunData(
    Map<Identifier, GunSpec> guns, Map<Identifier, AmmoSpec> ammo, Map<Identifier, ModSpec> mods) {

  public static final GunData EMPTY = new GunData(Map.of(), Map.of(), Map.of());

  public static final Codec<GunData> CODEC =
      RecordCodecBuilder.create(
          instance ->
              instance
                  .group(
                      Codec.unboundedMap(Identifier.CODEC, GunSpec.CODEC)
                          .fieldOf("guns")
                          .forGetter(GunData::guns),
                      Codec.unboundedMap(Identifier.CODEC, AmmoSpec.CODEC)
                          .fieldOf("ammo")
                          .forGetter(GunData::ammo),
                      Codec.unboundedMap(Identifier.CODEC, ModSpec.CODEC)
                          .fieldOf("mods")
                          .forGetter(GunData::mods))
                  .apply(instance, GunData::new));

  public GunData {
    guns = sorted(guns);
    ammo = sorted(ammo);
    mods = sorted(mods);
  }

  public Optional<GunSpec> gun(final Identifier id) {
    return Optional.ofNullable(guns.get(id));
  }

  public Optional<AmmoSpec> ammoFor(final ItemStack round) {
    return ammo.values().stream().filter(spec -> spec.items().matches(round)).findFirst();
  }

  public Optional<ModSpec> modFor(final ItemStack mod) {
    return mods.values().stream().filter(spec -> spec.items().matches(mod)).findFirst();
  }

  public GunData withOverrides(final GunOverrides overrides) {
    final Map<Identifier, GunSpec> overridden = new TreeMap<>(guns);
    overrides
        .guns()
        .forEach(
            (id, values) ->
                gun(id)
                    .ifPresent(
                        spec -> overridden.put(id, spec.withStats(overriddenStats(spec, values)))));
    return new GunData(overridden, ammo, mods);
  }

  private static GunStats overriddenStats(final GunSpec spec, final Map<GunStat, Double> values) {
    final EnumMap<GunStat, Double> next = new EnumMap<>(GunStat.class);
    next.putAll(spec.stats().explicit());
    next.putAll(values);
    return new GunStats(next);
  }

  private static <V> Map<Identifier, V> sorted(final Map<Identifier, V> values) {
    return Collections.unmodifiableMap(new TreeMap<>(values));
  }
}
