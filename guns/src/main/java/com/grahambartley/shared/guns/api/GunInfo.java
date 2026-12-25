package com.grahambartley.shared.guns.api;

import com.google.gson.JsonElement;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class GunInfo {

  private final Identifier id;
  private final GunSpec spec;
  private final GunStats stats;

  private GunInfo(final Identifier id, final GunSpec spec, final GunStats stats) {
    this.id = id;
    this.spec = spec;
    this.stats = stats;
  }

  public static Optional<GunInfo> of(final World world, final ItemStack gun) {
    return gun.getItem() instanceof GunItem item ? of(world, item.gun()) : Optional.empty();
  }

  public static Optional<GunInfo> of(final World world, final Identifier id) {
    return GunDefinitions.gun(world, id).map(spec -> new GunInfo(id, spec, spec.stats()));
  }

  public static Optional<GunInfo> held(final LivingEntity holder, final Hand hand) {
    return held(holder, hand, holder.getStackInHand(hand));
  }

  public static Optional<GunInfo> held(
      final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return ResolvedGun.of(holder, hand, gun)
        .map(resolved -> new GunInfo(resolved.id(), resolved.spec(), resolved.stats()));
  }

  public static DataResult<GunInfo> parse(final Identifier id, final JsonElement file) {
    return GunSpec.CODEC
        .parse(JsonOps.INSTANCE, file)
        .map(spec -> new GunInfo(id, spec, spec.stats()));
  }

  public GunInfo with(final Collection<GunModInfo> mods) {
    return new GunInfo(
        id,
        spec,
        StatChanges.apply(stats, mods.stream().map(mod -> mod.spec().changesOn(id)).toList()));
  }

  public Identifier id() {
    return id;
  }

  public Hands hands() {
    return spec.hands();
  }

  public FireAction action() {
    return spec.action();
  }

  public Feed feed() {
    return spec.feed();
  }

  public GunStats stats() {
    return stats;
  }

  public Set<String> modSlots() {
    return new TreeSet<>(spec.modSlots().keySet());
  }

  public boolean takes(final ItemStack mod, final String slot) {
    return spec.takes(mod, slot);
  }

  public boolean fires(final ItemStack round) {
    return spec.ammo().matches(round);
  }

  public boolean speedloadedBy(final ItemStack speedloader) {
    return spec.speedloader().map(match -> match.matches(speedloader)).orElse(false);
  }

  public boolean repairedBy(final ItemStack ingredient) {
    return spec.repairedBy(ingredient);
  }
}
