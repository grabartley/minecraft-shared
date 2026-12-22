package com.grahambartley.shared.guns.api;

import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.List;
import net.minecraft.item.ItemStack;

public record GunContents(
    ItemStack chamber,
    List<ItemStack> rounds,
    int charge,
    int wear,
    int sparks,
    boolean jammed,
    boolean soaked) {

  public GunContents {
    chamber = chamber.copy();
    rounds = Stacks.copies(rounds);
  }

  public static GunContents of(final ItemStack gun) {
    final GunState state = GunComponents.state(gun);
    return new GunContents(
        state.chamber(),
        state.feed(),
        state.charge(),
        state.wear(),
        state.sparks(),
        state.jammed(),
        state.soaked());
  }

  public static GunContents loaded(final ItemStack chamber, final List<ItemStack> rounds) {
    return new GunContents(chamber, rounds, 0, 0, 0, false, false);
  }

  public int count() {
    return chamber.getCount() + Stacks.count(rounds);
  }

  public void putIn(final ItemStack gun) {
    if (!(gun.getItem() instanceof GunItem)) {
      throw new IllegalArgumentException(gun + " is not a gun");
    }
    GunComponents.set(
        gun,
        GunComponents.state(gun)
            .withProgress(0)
            .withChamber(chamber)
            .withFeed(rounds)
            .withCharge(charge)
            .withWear(wear)
            .withSparks(sparks)
            .withJammed(jammed)
            .withSoaked(soaked));
  }
}
