package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.Hands;
import com.grahambartley.shared.guns.data.AmmoSpec;
import com.grahambartley.shared.guns.data.GunData;
import com.grahambartley.shared.guns.data.GunDefinitions;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.guns.data.GunLooks;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.ModSpec;
import com.grahambartley.shared.guns.data.MuzzleSmoke;
import com.grahambartley.shared.guns.data.StatChange;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class ResolvedGunTest {

  private static final StatChanges SUBSONIC =
      StatChanges.of(GunStat.HEARD_AT, StatChange.multiply(0.5));
  private static final StatChanges SUPPRESSED = StatChanges.of(GunStat.HEARD_AT, StatChange.set(8));
  private static final StatChanges SUPPRESSED_ON_A_RIFLE =
      StatChanges.of(GunStat.HEARD_AT, StatChange.set(12));
  private static final Identifier GUN = Identifier.of("test", "gun");
  private static final Identifier RIFLE = Identifier.of("test", "rifle");
  private static final StatChanges CROWDED = StatChanges.of(GunStat.CONE, StatChange.set(14));

  private static final GunEffects TRACER =
      new GunEffects(
          true,
          Optional.of(new GunEffects.Tracer(40, 1)),
          Optional.empty(),
          Optional.of(new GunEffects.Laser(8, 8, 1)),
          Optional.empty(),
          Optional.empty());
  private static final GunEffects LASER =
      new GunEffects(
          false,
          Optional.empty(),
          Optional.empty(),
          Optional.of(new GunEffects.Laser(64, 16, 2)),
          Optional.empty(),
          Optional.empty());

  @AfterEach
  void reset() {
    GunDefinitions.loaded(GunData.EMPTY);
  }

  private static GunEffects smoking(final MuzzleSmoke smoke) {
    return new GunEffects(
        false,
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.of(smoke));
  }

  private static GunSpec crowdable(final Hands hands) {
    final GunSpec base = TestGuns.servicePistol();
    return new GunSpec(
        hands,
        base.trigger(),
        base.feed(),
        base.ammo(),
        base.charge(),
        base.speedloader(),
        base.water(),
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        CROWDED,
        base.modSlots(),
        base.repair(),
        base.clips(),
        base.looks());
  }

  private static GunData data() {
    return new GunData(
        Map.of(),
        Map.of(Identifier.of("test", "subsonic"), new AmmoSpec(TestGuns.BALL, SUBSONIC, TRACER)),
        Map.of(
            Identifier.of("test", "suppressor"),
            new ModSpec(
                TestItems.match(TestItems.SUPPRESSOR),
                "muzzle",
                SUPPRESSED,
                Map.of(RIFLE, SUPPRESSED_ON_A_RIFLE),
                Optional.empty(),
                LASER)));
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
        ResolvedGun.changes(data(), GUN, crowdable(Hands.ONE), state, true));
    assertEquals(
        List.of(SUBSONIC, SUPPRESSED),
        ResolvedGun.changes(data(), GUN, crowdable(Hands.ONE), state, false));
  }

  @Test
  @DisplayName("a mod changes a gun it names by the amount for that gun")
  void changesForAGun() {
    final GunState state =
        GunState.EMPTY.withMods(Map.of("muzzle", new ItemStack(TestItems.SUPPRESSOR)));
    assertEquals(
        List.of(SUPPRESSED_ON_A_RIFLE),
        ResolvedGun.changes(data(), RIFLE, crowdable(Hands.ONE), state, false));
  }

  @ParameterizedTest(name = "a gun in the {0}, the other hand full {1}: cone {2}")
  @CsvSource({
    "MAIN_HAND, false, 0",
    "MAIN_HAND, true, 14",
    "OFF_HAND, false, 0",
    "OFF_HAND, true, 14"
  })
  @DisplayName("a held gun takes its crowded changes only while the other hand is full")
  void crowdedByTheOtherHand(final Hand hand, final boolean full, final double cone) {
    GunDefinitions.loaded(
        new GunData(Map.of(TestItems.PISTOL_ID, crowdable(Hands.ONE)), Map.of(), Map.of()));
    final ItemStack gun = new ItemStack(TestItems.PISTOL);
    final World world = mock(World.class);
    final LivingEntity holder = mock(LivingEntity.class);
    when(holder.getWorld()).thenReturn(world);
    when(holder.getStackInHand(hand)).thenReturn(gun);
    when(holder.getStackInHand(ResolvedGun.other(hand)))
        .thenReturn(full ? new ItemStack(Items.TORCH) : ItemStack.EMPTY);
    final ResolvedGun resolved = ResolvedGun.of(holder, hand, gun).orElseThrow();
    assertEquals(full, resolved.crowded());
    assertEquals(cone, resolved.stats().get(GunStat.CONE));
  }

  @Test
  @DisplayName("an empty gun with no mods has no changes")
  void noChanges() {
    assertTrue(
        ResolvedGun.changes(data(), GUN, crowdable(Hands.ONE), GunState.EMPTY, false).isEmpty());
  }

  @Test
  @DisplayName("a gun has its round's effects and its mods' effects, and a mod's come last")
  void effects() {
    final GunSpec spec = TestGuns.servicePistol();
    final GunState loaded = GunState.EMPTY.withChamber(new ItemStack(Items.IRON_NUGGET));
    assertEquals(GunEffects.NONE, ResolvedGun.effects(data(), spec, GunState.EMPTY));
    assertEquals(TRACER, ResolvedGun.effects(data(), spec, loaded));
    assertEquals(
        TRACER.then(LASER),
        ResolvedGun.effects(
            data(), spec, loaded.withMods(Map.of("muzzle", new ItemStack(TestItems.SUPPRESSOR)))));
  }

  @Test
  @DisplayName("a gun starts with its own effects, and its round and mods come after them")
  void ownEffects() {
    final GunEffects wisp = smoking(MuzzleSmoke.WISP);
    final GunSpec spec =
        TestGuns.looking(
            TestGuns.servicePistol(),
            new GunLooks(
                GunLooks.DEFAULTS.flashTexture(), Optional.empty(), Optional.empty(), wisp));
    final GunState loaded = GunState.EMPTY.withChamber(new ItemStack(Items.IRON_NUGGET));
    assertEquals(wisp, ResolvedGun.effects(data(), spec, GunState.EMPTY));
    assertEquals(wisp.then(TRACER), ResolvedGun.effects(data(), spec, loaded));
  }

  @Test
  @DisplayName("only a two handed gun is blocked by a full other hand")
  void blocked() {
    final Identifier id = Identifier.of("test", "gun");
    final GunSpec oneHanded = crowdable(Hands.ONE);
    final GunSpec twoHanded = crowdable(Hands.TWO);
    assertTrue(new ResolvedGun(id, twoHanded, twoHanded.stats(), GunEffects.NONE, true).blocked());
    assertFalse(
        new ResolvedGun(id, twoHanded, twoHanded.stats(), GunEffects.NONE, false).blocked());
    assertFalse(new ResolvedGun(id, oneHanded, oneHanded.stats(), GunEffects.NONE, true).blocked());
  }
}
