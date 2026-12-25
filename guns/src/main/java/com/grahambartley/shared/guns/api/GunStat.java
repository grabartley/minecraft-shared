package com.grahambartley.shared.guns.api;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum GunStat {
  DAMAGE("damage", 1.0, 0.0, 1000.0),
  PELLETS("pellets", 1.0, 1.0, 64.0),
  SPEED("speed", 5.0, 0.1, 20.0),
  GRAVITY("gravity", 0.0, 0.0, 1.0),
  TRUE_RANGE("true_range", 16.0, 0.0, 512.0),
  QUARTER_RANGE("quarter_range", 0.0, 0.0, 512.0),
  SPENT_RANGE("spent_range", 32.0, 1.0, 1024.0),
  CONE("cone", 0.0, 0.0, 90.0),
  AIMED_SPREAD("aimed_spread", 0.0, 0.0, 90.0),
  HIP_SPREAD("hip_spread", 0.0, 0.0, 90.0),
  MOVING_SPREAD("moving_spread", 0.0, 0.0, 90.0),
  AIMED_MOVING_SPREAD("aimed_moving_spread", 0.0, 0.0, 90.0),
  SETTLE_TICKS("settle_ticks", 10.0, 0.0, 200.0),
  SHAKEN_TICKS("shaken_ticks", 20.0, 0.0, 200.0),
  AIM_TICKS("aim_ticks", 4.0, 0.0, 100.0),
  AIMED_SPEED("aimed_speed", 1.0, 0.1, 2.0),
  ZOOM("zoom", 1.25, 1.0, 16.0),
  RECOIL("recoil", 0.0, 0.0, 90.0),
  SHAKE("shake", 1.0, 0.0, 10.0),
  RECOIL_SETTLE_TICKS("recoil_settle_ticks", 6.0, 0.0, 100.0),
  SIDE_RECOIL("side_recoil", 0.25, 0.0, 1.0),
  SNEAK_RECOIL("sneak_recoil", 0.75, 0.0, 1.0),
  BLOOM("bloom", 0.5, 0.0, 90.0),
  BLOOM_RECOVERY("bloom_recovery", 4.0, 0.0, 360.0),
  SPRINT_TO_FIRE_TICKS("sprint_to_fire_ticks", 0.0, 0.0, 100.0),
  DRAW_TICKS("draw_ticks", 0.0, 0.0, 200.0),
  SWAY("sway", 0.5, 0.0, 10.0),
  BREATH_TICKS("breath_ticks", 100.0, 0.0, 1200.0),
  BREATH_RECOVERY_TICKS("breath_recovery_ticks", 60.0, 0.0, 1200.0),
  PENETRATION("penetration", 2.0, 0.0, 16.0),
  PENETRATION_LOSS("penetration_loss", 0.2, 0.0, 1.0),
  PUSH_BACK("push_back", 0.0, 0.0, 10.0),
  KNOCKBACK("knockback", 0.0, 0.0, 10.0),
  KNOCKBACK_PELLETS("knockback_pellets", 1.0, 1.0, 64.0),
  FIRE_INTERVAL("fire_interval", 10.0, 1.0, 1200.0),
  BURST_SHOTS("burst_shots", 1.0, 1.0, 20.0),
  BURST_GAP("burst_gap", 2.0, 1.0, 100.0),
  CAPACITY("capacity", 1.0, 1.0, 1000.0),
  RELOAD_TICKS("reload_ticks", 20.0, 1.0, 2400.0),
  EMPTY_RELOAD_TICKS("empty_reload_ticks", 0.0, 0.0, 2400.0),
  SPEEDLOADER_RELOAD_TICKS("speedloader_reload_ticks", 0.0, 0.0, 2400.0),
  KEY_RELOADS("key_reloads", 1.0, 0.0, 1.0),
  HOLDER_SPEED("holder_speed", 1.0, 0.1, 2.0),
  CHARGE_SHOTS("charge_shots", 1.0, 1.0, 1000.0),
  HEARD_AT("heard_at", 16.0, 0.0, 256.0),
  SUPPRESSED("suppressed", 0.0, 0.0, 1.0),
  FLASH("flash", 1.0, 0.0, 1.0),
  FLASH_SIZE("flash_size", 0.4, 0.05, 1.0),
  SMOKE("smoke", 4.0, 0.0, 64.0),
  SPARKS("sparks", 4.0, 0.0, 64.0),
  FLASH_WIDTH("flash_width", 0.05, 0.0, 1.0),
  CLEAN_SHOTS("clean_shots", 0.0, 0.0, 10000.0),
  FOULED_SHOTS("fouled_shots", 0.0, 0.0, 10000.0),
  FOULED_RELOAD_PERCENT("fouled_reload_percent", 0.0, 0.0, 1000.0),
  FAILURES("failures", 1.0, 0.0, 1.0),
  FAILURE_START("failure_start", 0.0, 0.0, 100.0),
  FAILURE_STEP("failure_step", 0.0, 0.0, 100.0),
  FAILURE_MAX("failure_max", 100.0, 0.0, 100.0),
  CLEAR_TICKS("clear_ticks", 20.0, 1.0, 1200.0),
  CLEANING_TICKS("cleaning_ticks", 60.0, 1.0, 1200.0),
  UNARMOURED_DAMAGE("unarmoured_damage", 1.0, 0.0, 10.0),
  ARMOURED_DAMAGE("armoured_damage", 1.0, 0.0, 10.0),
  ARMOUR_SHARE("armour_share", 1.0, 0.0, 1.0),
  PIERCES_SHIELDS("pierces_shields", 0.0, 0.0, 1.0),
  LIMB_CHANCE("limb_chance", 1.0, 0.0, 10.0),
  HEAD_DAMAGE("head_damage", 1.0, 1.0, 10.0),
  BASH_DAMAGE("bash_damage", 3.0, 0.0, 1000.0);

  private static final Map<String, GunStat> BY_NAME =
      Arrays.stream(values()).collect(Collectors.toMap(GunStat::key, Function.identity()));

  private static final Map<String, List<GunStat>> RENAMED =
      Map.of("steady_spread", List.of(AIMED_SPREAD, HIP_SPREAD));

  private static final Set<String> REMOVED = Set.of("magazine_scale");

  private final String key;
  private final double defaultValue;
  private final double min;
  private final double max;

  GunStat(final String key, final double defaultValue, final double min, final double max) {
    this.key = key;
    this.defaultValue = defaultValue;
    this.min = min;
    this.max = max;
  }

  public static Optional<GunStat> byKey(final String key) {
    return Optional.ofNullable(BY_NAME.get(key));
  }

  public static List<GunStat> renamedTo(final String oldKey) {
    return RENAMED.getOrDefault(oldKey, List.of());
  }

  public static boolean removed(final String oldKey) {
    return REMOVED.contains(oldKey);
  }

  public String key() {
    return key;
  }

  public double defaultValue() {
    return defaultValue;
  }

  public double min() {
    return min;
  }

  public double max() {
    return max;
  }

  public double clamp(final double value) {
    return Double.isNaN(value) ? defaultValue : Math.clamp(value, min, max);
  }
}
