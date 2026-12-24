package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunItem;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.AmmoSpec;
import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public record ResolvedGun(
    Identifier id, GunSpec spec, GunStats stats, GunEffects effects, boolean crowded) {

  public static Optional<ResolvedGun> of(
      final LivingEntity holder, final Hand hand, final ItemStack gun) {
    return of(holder, gun, !holder.getStackInHand(other(hand)).isEmpty());
  }

  public static Optional<ResolvedGun> of(
      final LivingEntity holder, final ItemStack gun, final boolean crowded) {
    if (!(gun.getItem() instanceof GunItem item)) {
      return Optional.empty();
    }
    final GunData data = GunDefinitions.of(holder.getWorld());
    return data.gun(item.gun())
        .map(
            spec -> {
              final GunStats stats =
                  GunEvents.STATS
                      .invoker()
                      .modify(
                          holder,
                          gun,
                          StatChanges.apply(
                              spec.stats(),
                              changes(data, item.gun(), spec, GunComponents.state(gun), crowded)));
              return new ResolvedGun(
                  item.gun(), spec, stats, effects(data, spec, GunComponents.state(gun)), crowded);
            });
  }

  public static FeelSounds feel(final World world, final ItemStack gun) {
    return gun.getItem() instanceof GunItem item
        ? GunDefinitions.of(world)
            .gun(item.gun())
            .map(spec -> spec.sounds().feel())
            .orElse(FeelSounds.DEFAULTS)
        : FeelSounds.DEFAULTS;
  }

  public static Hand other(final Hand hand) {
    return hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
  }

  public static List<StatChanges> changes(
      final GunData data,
      final Identifier gun,
      final GunSpec spec,
      final GunState state,
      final boolean crowded) {
    final List<StatChanges> changes = new ArrayList<>();
    data.ammoFor(state.chamber()).map(AmmoSpec::changes).ifPresent(changes::add);
    for (final ItemStack mod : state.mods().values()) {
      data.modFor(mod).map(found -> found.changesOn(gun)).ifPresent(changes::add);
    }
    if (crowded) {
      changes.add(spec.crowded());
    }
    return changes;
  }

  public static GunEffects effects(final GunData data, final GunSpec spec, final GunState state) {
    GunEffects effects =
        spec.effects()
            .then(data.ammoFor(state.chamber()).map(AmmoSpec::effects).orElse(GunEffects.NONE));
    for (final ItemStack mod : state.mods().values()) {
      effects = effects.then(data.modFor(mod).map(ModSpec::effects).orElse(GunEffects.NONE));
    }
    return effects;
  }

  public boolean blocked() {
    return spec.twoHanded() && crowded;
  }
}
