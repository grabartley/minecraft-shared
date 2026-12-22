package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.data.Feed;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import net.minecraft.item.ItemStack;

public final class Feeds {

  private Feeds() {}

  public static int loaded(final GunSpec spec, final GunState state) {
    final int chambered = state.chambered() ? 1 : 0;
    return spec.feed() == Feed.MUZZLE ? chambered : chambered + Stacks.count(state.feed());
  }

  public static int capacity(final GunSpec spec, final GunStats stats) {
    if (spec.feed() == Feed.MUZZLE) {
      return 1;
    }
    return stats.integer(GunStat.CAPACITY) + (spec.racks() ? 0 : 1);
  }

  public static boolean full(final GunSpec spec, final GunStats stats, final GunState state) {
    if (spec.feed() == Feed.MUZZLE) {
      return ReloadPlan.fireable(spec, state);
    }
    return state.chambered() && !state.midReload() && ReloadPlan.room(stats, state) == 0;
  }

  public static GunState chamberNext(final GunSpec spec, final GunState state) {
    if (spec.feed() == Feed.MUZZLE || state.chambered() || state.feed().isEmpty()) {
      return state;
    }
    return state.withChamber(Stacks.top(state.feed())).withFeed(Stacks.popped(state.feed()));
  }

  public static GunState pushed(final GunSpec spec, final GunState state, final ItemStack round) {
    return ReloadPlan.loadsChamber(spec, state)
        ? state.withChamber(round)
        : state.withFeed(Stacks.pushed(state.feed(), round));
  }
}
