package com.grahambartley.shared.guns.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class HandLoadingTest {

  private static ItemStack balls(final int count) {
    return new ItemStack(Items.IRON_NUGGET, count);
  }

  private static GunState state(final boolean chambered, final int feed) {
    return GunState.EMPTY
        .withFeed(TestItems.feed(feed))
        .withChamber(chambered ? balls(1) : ItemStack.EMPTY);
  }

  @ParameterizedTest(name = "chambered {0}, {1} fed, {2} dropped: takes {3}")
  @CsvSource({
    "false, 0, 64, 13",
    "true, 0, 64, 12",
    "true, 9, 64, 3",
    "true, 9, 2, 2",
    "true, 12, 64, 0"
  })
  @DisplayName("rounds dropped on a gun fill its magazine and its chamber and no more")
  void taken(final boolean chambered, final int feed, final int dropped, final int taken) {
    final GunSpec spec = TestGuns.servicePistol();
    assertEquals(
        taken, HandLoading.taken(spec, spec.stats(), state(chambered, feed), balls(dropped)));
  }

  @Test
  @DisplayName("rounds that do not fit, and any round on a muzzle loader, are left alone")
  void refuses() {
    final GunSpec pistol = TestGuns.servicePistol();
    final GunSpec wheellock = TestGuns.wheellock();
    assertEquals(
        0,
        HandLoading.taken(
            pistol, pistol.stats(), GunState.EMPTY, new ItemStack(Items.GOLD_NUGGET, 5)));
    assertEquals(0, HandLoading.taken(wheellock, wheellock.stats(), GunState.EMPTY, balls(5)));
  }

  @ParameterizedTest(name = "chambered {0}, {1} fed, {2} loaded: {3} in the feed")
  @CsvSource({"false, 0, 1, 0", "false, 0, 5, 4", "true, 3, 5, 8"})
  @DisplayName("the first round loaded by hand goes in an empty chamber and the rest in the feed")
  void loaded(final boolean chambered, final int feed, final int loaded, final int after) {
    final GunState next = HandLoading.loaded(state(chambered, feed).withProgress(1), balls(loaded));
    assertTrue(next.chambered());
    assertEquals(after, Stacks.count(next.feed()));
    assertFalse(next.midReload());
  }
}
