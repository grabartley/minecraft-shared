package com.grahambartley.shared.guns;

import com.grahambartley.shared.guns.data.FailureKind;
import com.grahambartley.shared.guns.data.Feed;
import com.grahambartley.shared.guns.data.FireAction;
import com.grahambartley.shared.guns.data.GunSounds;
import com.grahambartley.shared.guns.data.GunSpec;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import com.grahambartley.shared.guns.data.Hands;
import com.grahambartley.shared.guns.data.ItemMatch;
import com.grahambartley.shared.guns.data.ReloadStep;
import com.grahambartley.shared.guns.data.StatChanges;
import com.grahambartley.shared.guns.data.StepAction;
import com.grahambartley.shared.guns.data.WaterRule;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;

public final class TestGuns {

  public static final ItemMatch BALL = ItemMatch.item(Identifier.ofVanilla("iron_nugget"));
  public static final ItemMatch POWDER = ItemMatch.item(Identifier.ofVanilla("gunpowder"));
  public static final ItemMatch MAGAZINE = ItemMatch.item(Identifier.of("test_guns", "magazine"));

  private TestGuns() {}

  public static ReloadStep step(final String name, final StepAction action) {
    return new ReloadStep(name, action, false, Optional.empty(), Optional.empty());
  }

  public static ReloadStep emptyOnly(final String name, final StepAction action) {
    return new ReloadStep(name, action, true, Optional.empty(), Optional.empty());
  }

  public static GunSpec wheellock() {
    return spec(
        Feed.MUZZLE,
        Optional.empty(),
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
        Optional.of(MAGAZINE),
        Optional.empty(),
        List.of(
            step("drop", StepAction.NONE),
            step("insert", StepAction.SWAP_MAGAZINE),
            emptyOnly("rack", StepAction.CHAMBER)),
        new GunStats(Map.of(GunStat.RELOAD_TICKS, 30.0, GunStat.EMPTY_RELOAD_TICKS, 40.0)));
  }

  public static GunSpec shotgun() {
    return spec(
        Feed.BY_HAND,
        Optional.empty(),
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
            Optional.empty(),
            List.of(step("insert", StepAction.INSERT_ROUND)),
            new GunStats(
                Map.of(
                    GunStat.CAPACITY, 5.0,
                    GunStat.RELOAD_TICKS, 12.0,
                    GunStat.SPEEDLOADER_RELOAD_TICKS, 30.0)));
    return new GunSpec(
        base.hands(),
        base.action(),
        base.feed(),
        base.ammo(),
        base.magazines(),
        base.charge(),
        Optional.of(SPEEDLOADER),
        base.aims(),
        base.water(),
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        base.crowded(),
        base.modSlots(),
        base.repair());
  }

  public static GunSpec reshaped(
      final GunSpec base,
      final FireAction action,
      final WaterRule water,
      final Map<String, List<ItemMatch>> modSlots) {
    return new GunSpec(
        base.hands(),
        action,
        base.feed(),
        base.ammo(),
        base.magazines(),
        base.charge(),
        base.speedloader(),
        base.aims(),
        water,
        base.failure(),
        base.steps(),
        base.sounds(),
        base.stats(),
        base.crowded(),
        modSlots,
        base.repair());
  }

  public static GunSpec mendedWith(final GunSpec base, final ItemMatch repair) {
    return new GunSpec(
        base.hands(),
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
        base.crowded(),
        base.modSlots(),
        Optional.of(repair));
  }

  public static GunSpec spec(
      final Feed feed,
      final Optional<ItemMatch> magazines,
      final Optional<ItemMatch> charge,
      final List<ReloadStep> steps,
      final GunStats stats) {
    return new GunSpec(
        Hands.ONE,
        FireAction.SEMI,
        feed,
        BALL,
        magazines,
        charge,
        Optional.empty(),
        false,
        WaterRule.NONE,
        FailureKind.MISFIRE,
        steps,
        GunSounds.NONE,
        stats,
        StatChanges.NONE,
        Map.of(),
        Optional.empty());
  }
}
