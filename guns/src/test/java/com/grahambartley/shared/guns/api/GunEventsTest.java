package com.grahambartley.shared.guns.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunEventsTest {

  private static final List<String> HEARD = new ArrayList<>();
  private static boolean listening;

  @BeforeAll
  static void listen() {
    GunEvents.FIRED.register(shot -> heard("first fired " + shot.heardAt()));
    GunEvents.FIRED.register(shot -> heard("second fired " + shot.heardAt()));
    GunEvents.LAUNCH.register(launch -> launched("first", launch, Items.SNOWBALL));
    GunEvents.LAUNCH.register(launch -> launched("second", launch, Items.SNOWBALL, Items.EGG));
    GunEvents.HIT.register((hit, damage) -> listening ? damage * 2 : damage);
    GunEvents.HIT.register((hit, damage) -> listening ? damage + hit.pellets() : damage);
    GunEvents.CUE.register((holder, hand, action) -> heard(hand + " " + action));
    GunEvents.STATS.register(
        (holder, gun, stats) ->
            listening ? stats.with(GunStat.DAMAGE, stats.get(GunStat.DAMAGE) + 1) : stats);
    GunEvents.STATS.register(
        (holder, gun, stats) ->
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
    GunEvents.SUBDUED.register((target, source) -> heard("first subdued"));
    GunEvents.SUBDUED.register((target, source) -> heard("second subdued"));
    GunEvents.BEAM.register(beam -> heard("first beam " + beam.to()));
    GunEvents.BEAM.register(beam -> heard("second beam " + beam.to()));
    GunEvents.LIGHT.register(light -> heard("first light " + light.block()));
    GunEvents.LIGHT.register(light -> heard("second light " + light.block()));
    GunEvents.BLOCK_HIT.register(hit -> heard("first stopped " + hit.hit().getBlockPos()));
    GunEvents.BLOCK_HIT.register(hit -> heard("second stopped " + hit.from()));
    GunEvents.TRACER.register(tracer -> heard("first tracer " + tracer.from()));
    GunEvents.TRACER.register(tracer -> heard("second tracer " + tracer.to()));
    GunEvents.MAY_HANDLE.register(
        (holder, gun, handling) -> !listening || handling != GunEvents.Handling.BASH);
    GunEvents.MAY_HANDLE.register(
        (holder, gun, handling) -> !listening || handling != GunEvents.Handling.RELOAD);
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

  private static Optional<ProjectileEntity> launched(
      final String listener, final GunEvents.Launch launch, final Item... rounds) {
    heard(listener + " launch " + launch.round().getItem());
    return List.of(rounds).contains(launch.round().getItem())
        ? Optional.of(new SnowballEntity(EntityType.SNOWBALL, null))
        : Optional.empty();
  }

  private static Optional<ProjectileEntity> launch(final Item round) {
    return GunEvents.LAUNCH
        .invoker()
        .launched(
            new GunEvents.Launch(
                null, Hand.MAIN_HAND, ItemStack.EMPTY, new ItemStack(round), GunStats.DEFAULTS));
  }

  @Test
  @DisplayName("the first listener to launch something wins and later ones are not asked")
  void firstLaunchWins() {
    assertTrue(launch(Items.SNOWBALL).isPresent());
    assertEquals(List.of("first launch minecraft:snowball"), HEARD);
  }

  @Test
  @DisplayName("a listener that launches nothing passes the shot on to the next")
  void launchPassedOn() {
    assertTrue(launch(Items.EGG).isPresent());
    assertEquals(List.of("first launch minecraft:egg", "second launch minecraft:egg"), HEARD);
  }

  @Test
  @DisplayName("nothing is launched when no listener wants the round")
  void nothingLaunched() {
    assertTrue(launch(Items.ARROW).isEmpty());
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
  @DisplayName("a shot made without saying so is no tracer")
  void plainShot() {
    assertFalse(
        new GunEvents.Shot(null, Hand.MAIN_HAND, ItemStack.EMPTY, ItemStack.EMPTY, null, 48)
            .tracer());
  }

  @Test
  @DisplayName("a shot made without stats has the default ones, heard as far as it says")
  void shotWithoutStats() {
    final GunStats stats =
        new GunEvents.Shot(null, Hand.MAIN_HAND, ItemStack.EMPTY, ItemStack.EMPTY, null, 48, true)
            .stats();
    assertEquals(GunStats.DEFAULTS.with(GunStat.HEARD_AT, 48), stats);
  }

  @Test
  @DisplayName("every subdued listener hears it in the order they registered")
  void subdued() {
    GunEvents.SUBDUED.invoker().subdued(null, null);
    assertEquals(List.of("first subdued", "second subdued"), HEARD);
  }

  @Test
  @DisplayName("every beam listener hears where a laser lands in the order they registered")
  void beam() {
    GunEvents.BEAM
        .invoker()
        .shone(
            new GunEvents.Beam(
                null,
                Hand.MAIN_HAND,
                ItemStack.EMPTY,
                Vec3d.ZERO,
                new Vec3d(1, 2, 3),
                null,
                List.of()));
    assertEquals(List.of("first beam (1.0, 2.0, 3.0)", "second beam (1.0, 2.0, 3.0)"), HEARD);
  }

  @Test
  @DisplayName("every light listener hears the block a light falls on in the order they registered")
  void light() {
    final BlockPos block = new BlockPos(1, 2, 3);
    GunEvents.LIGHT
        .invoker()
        .lit(
            new GunEvents.Light(
                null, Hand.MAIN_HAND, ItemStack.EMPTY, Vec3d.ZERO, Vec3d.ZERO, block, List.of()));
    assertEquals(List.of("first light " + block, "second light " + block), HEARD);
  }

  @Test
  @DisplayName("every block hit listener hears where a shot stops in the order they registered")
  void blockHit() {
    final BlockPos block = new BlockPos(1, 2, 3);
    GunEvents.BLOCK_HIT
        .invoker()
        .stopped(
            new GunEvents.BlockHit(
                null,
                new BlockHitResult(Vec3d.ZERO, Direction.UP, block, false),
                new Vec3d(4, 5, 6),
                ItemStack.EMPTY,
                ItemStack.EMPTY));
    assertEquals(List.of("first stopped " + block, "second stopped (4.0, 5.0, 6.0)"), HEARD);
  }

  @Test
  @DisplayName("every tracer listener hears both ends of a stretch in the order they registered")
  void tracer() {
    GunEvents.TRACER
        .invoker()
        .flew(
            new GunEvents.Tracer(
                null, ItemStack.EMPTY, ItemStack.EMPTY, new Vec3d(1, 2, 3), new Vec3d(4, 5, 6)));
    assertEquals(List.of("first tracer (1.0, 2.0, 3.0)", "second tracer (4.0, 5.0, 6.0)"), HEARD);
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
        50.0, GunEvents.STATS.invoker().modify(null, ItemStack.EMPTY, stats).get(GunStat.DAMAGE));
  }

  @Test
  @DisplayName("every idle interact listener hears the gun in the order they registered")
  void idleInteract() {
    GunEvents.IDLE_INTERACT.invoker().interacted(null, new ItemStack(Items.STICK));
    assertEquals(List.of("first idle minecraft:stick", "second idle minecraft:stick"), HEARD);
  }

  @ParameterizedTest(name = "{0} is allowed: {1}")
  @CsvSource({
    "RELOAD, false",
    "CLEAR, true",
    "CLEAN, true",
    "INSPECT, true",
    "BASH, false",
    "SWITCH_LIGHT, true",
  })
  @DisplayName("a gun may be handled only when every listener agrees")
  void mayHandle(final GunEvents.Handling handling, final boolean allowed) {
    assertEquals(
        allowed, GunEvents.MAY_HANDLE.invoker().mayHandle(null, ItemStack.EMPTY, handling));
  }

  @Test
  @DisplayName("worn supplies from every listener are gathered together")
  void wornSupplies() {
    assertEquals(
        List.of(Items.BUNDLE, Items.SHULKER_BOX),
        GunEvents.WORN_SUPPLIES.invoker().worn(null).stream().map(ItemStack::getItem).toList());
  }
}
