package com.grahambartley.shared.guns.item;

import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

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
