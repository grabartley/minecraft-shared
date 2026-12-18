package com.grahambartley.shared.guns.reload;

import com.grahambartley.shared.guns.data.Feed;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.item.MagazineItem;
import com.grahambartley.shared.guns.rule.ReloadPlan;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.MagazineContents;
import com.grahambartley.shared.guns.state.Stacks;
import net.minecraft.item.ItemStack;

public final class Feeds {

  private Feeds() {}

  public static int loaded(final GunSpec spec, final GunState state) {
    final int chambered = state.chambered() ? 1 : 0;
    return switch (spec.feed()) {
      case MUZZLE -> chambered;
      case MAGAZINE -> chambered + GunComponents.magazine(state.magazine()).count();
      case BY_HAND -> chambered + Stacks.count(state.feed());
    };
  }

  public static int capacity(final GunSpec spec, final GunStats stats, final GunState state) {
    return switch (spec.feed()) {
      case MUZZLE -> 1;
      case MAGAZINE -> magazineCapacity(stats, state.magazine()) + 1;
      case BY_HAND -> stats.integer(GunStat.CAPACITY) + 1;
    };
  }

  public static boolean full(final GunSpec spec, final GunStats stats, final GunState state) {
    if (spec.feed() == Feed.MUZZLE) {
      return ReloadPlan.fireable(spec, state);
    }
    if (spec.feed() == Feed.MAGAZINE && state.magazine().isEmpty()) {
      return false;
    }
    return state.chambered()
        && !state.midReload()
        && loaded(spec, state) >= capacity(spec, stats, state);
  }

  public static GunState chamberNext(final GunSpec spec, final GunState state) {
    if (state.chambered()) {
      return state;
    }
    return switch (spec.feed()) {
      case MUZZLE -> state;
      case MAGAZINE -> {
        final MagazineContents contents = GunComponents.magazine(state.magazine());
        if (contents.isEmpty()) {
          yield state;
        }
        final ItemStack magazine = state.magazine().copy();
        GunComponents.setMagazine(magazine, contents.popped());
        yield state.withChamber(contents.top()).withMagazine(magazine);
      }
      case BY_HAND ->
          state.feed().isEmpty()
              ? state
              : state.withChamber(Stacks.top(state.feed())).withFeed(Stacks.popped(state.feed()));
    };
  }

  public static int magazineCapacity(final GunStats stats, final ItemStack magazine) {
    return (int) Math.round(MagazineItem.capacity(magazine) * stats.get(GunStat.MAGAZINE_SCALE));
  }

  public static boolean scalesMagazines(final GunStats stats) {
    return stats.get(GunStat.MAGAZINE_SCALE) > 1.0;
  }

  public static int magazineRounds(final ItemStack magazine) {
    return GunComponents.magazine(magazine).count();
  }
}
