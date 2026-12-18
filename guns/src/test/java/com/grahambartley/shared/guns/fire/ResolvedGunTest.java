package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.data.AmmoSpec;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.Hands;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.data.StatChange;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class ResolvedGunTest {

  private static final StatChanges SUBSONIC =
      StatChanges.of(GunStat.HEARD_AT, StatChange.multiply(0.5));
  private static final StatChanges SUPPRESSED = StatChanges.of(GunStat.HEARD_AT, StatChange.set(8));
  private static final StatChanges CROWDED = StatChanges.of(GunStat.CONE, StatChange.set(14));

  private static GunSpec crowdable(final Hands hands) {
    final GunSpec base = TestGuns.servicePistol();
    return new GunSpec(
        hands,
        base.action(),
        base.feed(),
        base.ammo(),
        base.magazines(),
        base.charge(),
        base.speedloader(),
        base.aims(),
        base.water(),
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        CROWDED,
        base.modSlots(),
        base.repair());
  }

  private static GunData data() {
    return new GunData(
        Map.of(),
        Map.of(Identifier.of("test", "subsonic"), new AmmoSpec(TestGuns.BALL, SUBSONIC)),
        Map.of(
            Identifier.of("test", "suppressor"),
            new ModSpec(
                TestItems.match(TestItems.SUPPRESSOR), "muzzle", SUPPRESSED, Optional.empty())));
  }

  @Test
  @DisplayName("the other hand of each hand is the opposite one")
  void other() {
    assertEquals(Hand.OFF_HAND, ResolvedGun.other(Hand.MAIN_HAND));
    assertEquals(Hand.MAIN_HAND, ResolvedGun.other(Hand.OFF_HAND));
  }

  @Test
  @DisplayName("the round's changes come first, then each mod's, then the crowded changes")
  void changesInOrder() {
    final GunState state =
        GunState.EMPTY
            .withChamber(new ItemStack(Items.IRON_NUGGET))
            .withMods(Map.of("muzzle", new ItemStack(TestItems.SUPPRESSOR)));
    assertEquals(
        List.of(SUBSONIC, SUPPRESSED, CROWDED),
        ResolvedGun.changes(data(), crowdable(Hands.ONE), state, true));
    assertEquals(
        List.of(SUBSONIC, SUPPRESSED),
        ResolvedGun.changes(data(), crowdable(Hands.ONE), state, false));
  }

  @Test
  @DisplayName("an empty gun with no mods has no changes")
  void noChanges() {
    assertTrue(ResolvedGun.changes(data(), crowdable(Hands.ONE), GunState.EMPTY, false).isEmpty());
  }

  @Test
  @DisplayName("only a two handed gun is blocked by a full other hand")
  void blocked() {
    final Identifier id = Identifier.of("test", "gun");
    final GunSpec oneHanded = crowdable(Hands.ONE);
    final GunSpec twoHanded = crowdable(Hands.TWO);
    assertTrue(new ResolvedGun(id, twoHanded, twoHanded.stats(), true).blocked());
    assertFalse(new ResolvedGun(id, twoHanded, twoHanded.stats(), false).blocked());
    assertFalse(new ResolvedGun(id, oneHanded, oneHanded.stats(), true).blocked());
  }
}
