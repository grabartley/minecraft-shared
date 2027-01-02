package com.grahambartley.shared.guns;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.guns.api.Feed;
import com.grahambartley.shared.guns.api.FireAction;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.api.Hands;
import com.grahambartley.shared.guns.data.FailureKind;
import com.grahambartley.shared.guns.data.GunClips;
import com.grahambartley.shared.guns.data.GunLooks;
import com.grahambartley.shared.guns.data.GunSounds;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunTrigger;
import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StatChange;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.data.WaterRule;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class TestGuns {

  public static final ItemMatch BALL = ItemMatch.item(Identifier.ofVanilla("iron_nugget"));
  public static final ItemMatch POWDER = ItemMatch.item(Identifier.ofVanilla("gunpowder"));
  public static final int PISTOL_CAPACITY = 12;

  public static final StatChanges CROWDED = StatChanges.of(GunStat.CONE, StatChange.set(14));

  private TestGuns() {}

  public static LivingEntity holder(final ItemStack main, final ItemStack off) {
    final World world = mock(World.class);
    final LivingEntity holder = mock(LivingEntity.class);
    when(holder.getWorld()).thenReturn(world);
    when(holder.getStackInHand(Hand.MAIN_HAND)).thenReturn(main);
    when(holder.getStackInHand(Hand.OFF_HAND)).thenReturn(off);
    return holder;
  }

  public static GunSpec crowdable(final Hands hands) {
    final GunSpec base = servicePistol();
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

  public static ReloadStep step(final String name, final StepAction action) {
    return new ReloadStep(
        name, action, false, Optional.empty(), Optional.empty(), Optional.empty());
  }

  public static ReloadStep emptyOnly(final String name, final StepAction action) {
    return new ReloadStep(name, action, true, Optional.empty(), Optional.empty(), Optional.empty());
  }

  public static GunSpec wheellock() {
    return spec(
        Feed.MUZZLE,
        Optional.of(POWDER),
        List.of(
            step("prime", StepAction.SPEND_CHARGE),
            step("seat", StepAction.SEAT_ROUND),
            step("ram", StepAction.NONE)),
        new GunStats(
            Map.of(
                GunStat.DAMAGE, 9.0,
                GunStat.RELOAD_TICKS, 130.0,
                GunStat.CHARGE_SHOTS, 20.0)));
  }

  public static GunSpec servicePistol() {
    return spec(
        Feed.MAGAZINE,
        Optional.empty(),
        List.of(
            step("drop", StepAction.NONE),
            step("insert", StepAction.SWAP_MAGAZINE),
            emptyOnly("rack", StepAction.CHAMBER)),
        new GunStats(
            Map.of(
                GunStat.CAPACITY, (double) PISTOL_CAPACITY,
                GunStat.RELOAD_TICKS, 30.0,
                GunStat.EMPTY_RELOAD_TICKS, 40.0)));
  }

  public static GunSpec shotgun() {
    return spec(
        Feed.BY_HAND,
        Optional.empty(),
        List.of(step("insert", StepAction.INSERT_ROUND), emptyOnly("rack", StepAction.CHAMBER)),
        new GunStats(Map.of(GunStat.CAPACITY, 5.0)));
  }

  public static final ItemMatch SPEEDLOADER = ItemMatch.item(Identifier.ofVanilla("clock"));

  public static GunSpec revolver() {
    final GunSpec base =
        spec(
            Feed.BY_HAND,
            Optional.empty(),
            List.of(step("insert", StepAction.INSERT_ROUND)),
            new GunStats(
                Map.of(
                    GunStat.CAPACITY, 5.0,
                    GunStat.RELOAD_TICKS, 12.0,
                    GunStat.SPEEDLOADER_RELOAD_TICKS, 30.0)));
    return new GunSpec(
        base.hands(),
        base.trigger(),
        base.feed(),
        base.ammo(),
        base.charge(),
        Optional.of(SPEEDLOADER),
        base.water(),
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        base.crowded(),
        base.modSlots(),
        base.repair(),
        base.clips(),
        base.looks());
  }

  public static GunSpec reshaped(
      final GunSpec base,
      final FireAction action,
      final WaterRule water,
      final Map<String, List<ItemMatch>> modSlots) {
    return new GunSpec(
        base.hands(),
        new GunTrigger(action, base.controls()),
        base.feed(),
        base.ammo(),
        base.charge(),
        base.speedloader(),
        water,
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        base.crowded(),
        modSlots,
        base.repair(),
        base.clips(),
        base.looks());
  }

  public static GunSpec looking(final GunSpec base, final GunLooks looks) {
    return new GunSpec(
        base.hands(),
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
        base.crowded(),
        base.modSlots(),
        base.repair(),
        base.clips(),
        looks);
  }

  public static GunSpec clipped(final GunSpec base, final GunClips clips) {
    return new GunSpec(
        base.hands(),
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
        base.crowded(),
        base.modSlots(),
        base.repair(),
        clips,
        base.looks());
  }

  public static GunSpec fedBy(final GunSpec base, final Feed feed) {
    return new GunSpec(
        base.hands(),
        base.trigger(),
        feed,
        base.ammo(),
        base.charge(),
        base.speedloader(),
        base.water(),
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        base.crowded(),
        base.modSlots(),
        base.repair(),
        base.clips(),
        base.looks());
  }

  public static GunSpec mendedWith(final GunSpec base, final ItemMatch repair) {
    return new GunSpec(
        base.hands(),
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
        base.crowded(),
        base.modSlots(),
        Optional.of(repair),
        base.clips(),
        base.looks());
  }

  public static GunSpec spec(
      final Feed feed,
      final Optional<ItemMatch> charge,
      final List<ReloadStep> steps,
      final GunStats stats) {
    return new GunSpec(
        Hands.ONE,
        GunTrigger.DEFAULTS,
        feed,
        BALL,
        charge,
        Optional.empty(),
        WaterRule.NONE,
        FailureKind.MISFIRE,
        steps,
        GunSounds.NONE,
        stats,
        StatChanges.NONE,
        Map.of(),
        Optional.empty(),
        GunClips.NONE,
        GunLooks.DEFAULTS);
  }
}
