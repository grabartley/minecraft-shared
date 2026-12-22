package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.data.Feed;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.fire.ResolvedGun;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Optional;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

public record AmmoCount(int loaded, int capacity, ItemStack type, int carried, boolean endless) {

  static final int LOW_PARTS = 4;

  public static Optional<AmmoCount> of(final PlayerEntity player, final Hand hand) {
    final ItemStack gun = player.getStackInHand(hand);
    return ResolvedGun.of(player, hand, gun)
        .map(
            resolved ->
                of(
                    resolved.spec(),
                    resolved.stats(),
                    GunComponents.state(gun),
                    new CarriedSupply(player)));
  }

  static AmmoCount of(
      final GunSpec spec, final GunStats stats, final GunState state, final CarriedSupply supply) {
    final int loaded =
        spec.feed() == Feed.MUZZLE && state.midReload() ? 0 : Feeds.loaded(spec, state);
    final ItemStack type = type(spec, state, supply, loaded);
    return new AmmoCount(
        loaded, Feeds.capacity(spec, stats), type, carried(supply, type), supply.free());
  }

  public boolean empty() {
    return loaded == 0;
  }

  public boolean low() {
    return loaded * LOW_PARTS <= capacity;
  }

  private static ItemStack type(
      final GunSpec spec, final GunState state, final CarriedSupply supply, final int loaded) {
    final boolean known = spec.ammo().matches(state.type());
    if (known && (loaded > 0 || carried(supply, state.type()) > 0)) {
      return state.type();
    }
    return supply
        .first(spec.ammo()::matches)
        .or(() -> known ? Optional.of(state.type()) : Optional.empty())
        .or(() -> spec.ammo().first().map(ItemStack::new))
        .orElse(ItemStack.EMPTY);
  }

  private static int carried(final CarriedSupply supply, final ItemStack type) {
    return type.isEmpty() ? 0 : supply.count(stack -> stack.isOf(type.getItem()));
  }
}
