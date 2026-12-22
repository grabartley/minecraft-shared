package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

public final class GunMods {

  private GunMods() {}

  public static Optional<ModSpec> fitting(
      final GunSpec spec, final GunData data, final ItemStack mod) {
    return data.modFor(mod)
        .filter(
            found ->
                spec.modSlots().getOrDefault(found.slot(), List.of()).stream()
                    .anyMatch((ItemMatch match) -> match.matches(mod)));
  }

  public static Optional<ItemStack> fit(
      final ItemStack gun, final ItemStack mod, final GunData data) {
    final Optional<GunSpec> spec = spec(gun, data);
    if (spec.isEmpty()) {
      return Optional.empty();
    }
    return fitting(spec.get(), data, mod)
        .map(
            found -> {
              final GunState state = GunComponents.state(gun);
              final Map<String, ItemStack> mods = new TreeMap<>(state.mods());
              final ItemStack removed = mods.getOrDefault(found.slot(), ItemStack.EMPTY);
              mods.put(found.slot(), mod.copyWithCount(1));
              GunComponents.set(gun, state.withMods(mods));
              return removed;
            });
  }

  public static Optional<String> slotFor(
      final ItemStack gun, final ItemStack mod, final GunData data) {
    return spec(gun, data).flatMap(spec -> fitting(spec, data, mod)).map(ModSpec::slot);
  }

  public static ItemStack remove(final ItemStack gun, final String slot) {
    final GunState state = GunComponents.state(gun);
    final Map<String, ItemStack> mods = new TreeMap<>(state.mods());
    final ItemStack removed = mods.remove(slot);
    if (removed == null) {
      return ItemStack.EMPTY;
    }
    GunComponents.set(gun, state.withMods(mods));
    return removed;
  }

  public static Map<String, ItemStack> fitted(final ItemStack gun) {
    final Map<String, ItemStack> fitted = new TreeMap<>();
    GunComponents.state(gun).mods().forEach((slot, mod) -> fitted.put(slot, mod.copy()));
    return fitted;
  }

  public static Optional<ItemStack> fit(
      final PlayerEntity player, final ItemStack gun, final ItemStack mod) {
    final Optional<ItemStack> replaced =
        fit(gun, mod, GunDefinitions.of(player.getWorld())).map(ItemStack::copy);
    replaced.ifPresent(old -> giveBackSpareRounds(player, gun));
    return replaced;
  }

  public static ItemStack remove(
      final PlayerEntity player, final ItemStack gun, final String slot) {
    final ItemStack removed = remove(gun, slot);
    giveBackSpareRounds(player, gun);
    return removed;
  }

  static List<Text> gunsFitting(final GunData data, final ItemStack mod) {
    return Registries.ITEM.stream()
        .filter(GunItem.class::isInstance)
        .map(ItemStack::new)
        .filter(gun -> spec(gun, data).flatMap(spec -> fitting(spec, data, mod)).isPresent())
        .map(ItemStack::getName)
        .toList();
  }

  private static void giveBackSpareRounds(final PlayerEntity player, final ItemStack gun) {
    final GunState state = GunComponents.state(gun);
    final int capacity =
        ResolvedGun.of(player, gun, false)
            .map(resolved -> resolved.stats().integer(GunStat.CAPACITY))
            .orElse(Integer.MAX_VALUE);
    if (Stacks.count(state.feed()) <= capacity) {
      return;
    }
    GunComponents.set(gun, state.withFeed(Stacks.topmost(state.feed(), capacity)));
    if (!player.isInCreativeMode()) {
      Stacks.beneath(state.feed(), capacity).stream()
          .map(ItemStack::copy)
          .forEach(player.getInventory()::offerOrDrop);
    }
  }

  public static void wear(final ItemStack gun, final GunData data) {
    final GunState state = GunComponents.state(gun);
    if (state.mods().values().stream().noneMatch(ItemStack::isDamageable)) {
      return;
    }
    final Map<String, ItemStack> mods = new TreeMap<>();
    state.mods().forEach((slot, mod) -> mods.put(slot, worn(mod, data)));
    GunComponents.set(gun, state.withMods(mods));
  }

  static ItemStack worn(final ItemStack mod, final GunData data) {
    if (!mod.isDamageable()) {
      return mod;
    }
    final ItemStack used = mod.copy();
    used.setDamage(used.getDamage() + 1);
    if (used.getDamage() < used.getMaxDamage()) {
      return used;
    }
    return data.modFor(mod)
        .flatMap(ModSpec::worn)
        .flatMap(Registries.ITEM::getOrEmpty)
        .map(ItemStack::new)
        .orElse(ItemStack.EMPTY);
  }

  private static Optional<GunSpec> spec(final ItemStack gun, final GunData data) {
    return gun.getItem() instanceof GunItem item ? data.gun(item.gun()) : Optional.empty();
  }
}
