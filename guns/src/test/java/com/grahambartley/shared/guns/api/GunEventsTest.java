package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.guns.MinecraftBootstrapExtension;
import com.grahambartley.shared.guns.TestGuns;
import com.grahambartley.shared.guns.data.GunStat;
import com.grahambartley.shared.guns.data.GunStats;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunEventsTest {

  private static final List<String> HEARD = new ArrayList<>();
  private static boolean listening;

  @BeforeAll
  static void listen() {
    GunEvents.FIRED.register(shot -> heard("first fired " + shot.heardAt()));
    GunEvents.FIRED.register(shot -> heard("second fired " + shot.heardAt()));
    GunEvents.HIT.register((hit, damage) -> listening ? damage * 2 : damage);
    GunEvents.HIT.register((hit, damage) -> listening ? damage + hit.pellets() : damage);
    GunEvents.CUE.register((holder, hand, action) -> heard(hand + " " + action));
    GunEvents.STATS.register(
        (holder, gun, spec, stats) ->
            listening ? stats.with(GunStat.DAMAGE, stats.get(GunStat.DAMAGE) + 1) : stats);
    GunEvents.STATS.register(
        (holder, gun, spec, stats) ->
            listening ? stats.with(GunStat.DAMAGE, stats.get(GunStat.DAMAGE) * 10) : stats);
    GunEvents.IDLE_INTERACT.register((player, gun) -> heard("first idle " + gun.getItem()));
    GunEvents.IDLE_INTERACT.register((player, gun) -> heard("second idle " + gun.getItem()));
    GunEvents.MOD_REFUSED.register(
        (player, gun, mod, reason) ->
            heard(
                "first refused " + gun.getItem() + " " + mod.getItem() + " " + reason.getString()));
    GunEvents.MOD_REFUSED.register(
        (player, gun, mod, reason) ->
            heard(
                "second refused "
                    + gun.getItem()
                    + " "
                    + mod.getItem()
                    + " "
                    + reason.getString()));
    GunEvents.WORN_SUPPLIES.register(
        player -> listening ? List.of(new ItemStack(Items.BUNDLE)) : List.of());
    GunEvents.WORN_SUPPLIES.register(
        player -> listening ? List.of(new ItemStack(Items.SHULKER_BOX)) : List.of());
  }

  @Test
  @DisplayName("every listener hears a refused mod with the gun, the mod and the reason")
  void modRefused() {
    GunEvents.MOD_REFUSED
        .invoker()
        .refused(null, new ItemStack(Items.CROSSBOW), new ItemStack(Items.STICK), Text.of("no"));
    assertEquals(
        List.of(
            "first refused minecraft:crossbow minecraft:stick no",
            "second refused minecraft:crossbow minecraft:stick no"),
        HEARD);
  }

  private static void heard(final String line) {
    if (listening) {
      HEARD.add(line);
    }
  }

  @BeforeEach
  void start() {
    HEARD.clear();
    listening = true;
  }

  @AfterEach
  void stop() {
    listening = false;
  }

  @Test
  @DisplayName("every fired listener hears each shot in the order they registered")
  void fired() {
    GunEvents.FIRED
        .invoker()
        .fired(
            new GunEvents.Shot(null, Hand.MAIN_HAND, ItemStack.EMPTY, ItemStack.EMPTY, null, 48));
    assertEquals(List.of("first fired 48.0", "second fired 48.0"), HEARD);
  }

  @Test
  @DisplayName("hit listeners each change the damage the one before them passed on")
  void hit() {
    final GunEvents.Hit hit =
        new GunEvents.Hit(
            null, null, null, Vec3d.ZERO, ItemStack.EMPTY, ItemStack.EMPTY, 3, false, 0.0);
    assertEquals(13.0, GunEvents.HIT.invoker().damage(hit, 5.0));
  }

  @Test
  @DisplayName("cue listeners hear the hand and the action")
  void cue() {
    GunEvents.CUE.invoker().cued(null, Hand.OFF_HAND, GunEvents.JAM);
    assertEquals(List.of("OFF_HAND jam"), HEARD);
  }

  @Test
  @DisplayName("stats listeners each change the stats the one before them passed on")
  void stats() {
    final GunStats stats = new GunStats(Map.of(GunStat.DAMAGE, 4.0));
    assertEquals(
        50.0,
        GunEvents.STATS
            .invoker()
            .modify(null, ItemStack.EMPTY, TestGuns.wheellock(), stats)
            .get(GunStat.DAMAGE));
  }

  @Test
  @DisplayName("every idle interact listener hears the gun in the order they registered")
  void idleInteract() {
    GunEvents.IDLE_INTERACT.invoker().interacted(null, new ItemStack(Items.STICK));
    assertEquals(List.of("first idle minecraft:stick", "second idle minecraft:stick"), HEARD);
  }

  @Test
  @DisplayName("worn supplies from every listener are gathered together")
  void wornSupplies() {
    assertEquals(
        List.of(Items.BUNDLE, Items.SHULKER_BOX),
        GunEvents.WORN_SUPPLIES.invoker().worn(null).stream().map(ItemStack::getItem).toList());
  }
}
