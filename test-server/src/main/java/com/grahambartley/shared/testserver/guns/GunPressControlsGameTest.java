package com.grahambartley.shared.testserver.guns;

import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.clips;
import static com.grahambartley.shared.testserver.guns.GunClipsGameTest.join;

import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunChannels;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.item.PressedClears;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.rule.GunControls;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunPressControlsGameTest implements FabricGameTest {

  private static final int START = TestPlayers.READY;
  private static final int CLEAR_TICKS = 20;
  private static final int IN_FEED = 3;
  private static final int CLEAN_SHOTS = 60;
  private static final BlockPos FEET = new BlockPos(2, 2, 2);

  private static ItemStack jammed() {
    final ItemStack gun = GunKit.chambered(GunFixtures.REVOLVER, IN_FEED);
    GunComponents.set(gun, GunComponents.state(gun).withJammed(true));
    return gun;
  }

  private static int inFeed(final ItemStack gun) {
    return GunComponents.state(gun).feed().stream().mapToInt(ItemStack::getCount).sum();
  }

  private static ItemStack dropped(final TestContext context) {
    return context
        .getWorld()
        .getEntitiesByClass(
            ItemEntity.class,
            context.getTestBox().expand(2.0),
            item -> item.getStack().isOf(GunFixtures.REVOLVER))
        .getFirst()
        .getStack();
  }

  private static void checkCleared(
      final TestContext context,
      final ServerPlayerEntity player,
      final Hand hand,
      final ItemStack gun) {
    context.assertFalse(GunComponents.state(gun).jammed(), "the jam is cleared");
    context.assertTrue(GunComponents.state(gun).chambered(), "the next round is chambered");
    context.assertEquals(inFeed(gun), IN_FEED - 1, "the rounds left once the jammed one is gone");
    context.assertFalse(PressedClears.clearing(player), "the clear is over");
    context.assertEquals(
        clips(player, player, GunChannels.action(hand)),
        List.of("dry_click", "clear"),
        "the clips of one press");
    context.assertTrue(
        PlayerClips.playing(player, GunChannels.action(hand)).isEmpty(), "the clip has ended");
  }

  private static void checkStopped(
      final TestContext context, final Function<ServerPlayerEntity, ItemStack> stop) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final AtomicReference<ItemStack> gun = new AtomicReference<>();
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, jammed());
          GunKit.pull(player);
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertTrue(PressedClears.clearing(player), "the clear is running");
          gun.set(stop.apply(player));
        });
    context.runAtTick(
        START + 2 * CLEAR_TICKS,
        () -> {
          context.assertFalse(PressedClears.clearing(player), "the clear has stopped");
          context.assertTrue(GunComponents.state(gun.get()).jammed(), "the gun stays jammed");
          context.assertEquals(inFeed(gun.get()), IN_FEED, "the rounds in a gun left jammed");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.onePullClearsAJamWithNothingHeld",
      tickLimit = START + CLEAR_TICKS + 10)
  public void onePullClearsAJamWithNothingHeld(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = jammed();
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, gun);
          GunKit.pull(player);
          context.assertFalse(player.isUsingItem(), "a pressed clear holds nothing");
        });
    context.runAtTick(START + CLEAR_TICKS / 2, () -> GunKit.pull(player));
    context.runAtTick(
        START + CLEAR_TICKS - 2,
        () -> context.assertTrue(GunComponents.state(gun).jammed(), "the clear takes its time"));
    context.runAtTick(
        START + CLEAR_TICKS + 3,
        () -> {
          checkCleared(context, player, Hand.MAIN_HAND, gun);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.switchingItemLeavesTheGunJammed",
      tickLimit = START + 2 * CLEAR_TICKS + 5)
  public void switchingItemLeavesTheGunJammed(final TestContext context) {
    checkStopped(
        context,
        player -> {
          final ItemStack gun = player.getMainHandStack();
          player.getInventory().selectedSlot = 5;
          return gun;
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.droppingTheGunLeavesItJammed",
      tickLimit = START + 2 * CLEAR_TICKS + 5)
  public void droppingTheGunLeavesItJammed(final TestContext context) {
    checkStopped(
        context,
        player -> {
          player.dropSelectedItem(true);
          return dropped(context);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.dyingLeavesTheGunJammed",
      tickLimit = START + 2 * CLEAR_TICKS + 5)
  public void dyingLeavesTheGunJammed(final TestContext context) {
    checkStopped(
        context,
        player -> {
          player.kill();
          return dropped(context);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.oneUseClearsTheOtherHandsGun",
      tickLimit = START + CLEAR_TICKS + 10)
  public void oneUseClearsTheOtherHandsGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = jammed();
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.REVOLVER, IN_FEED));
          player.setStackInHand(Hand.OFF_HAND, gun);
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(START + 3, player::stopUsingItem);
    context.runAtTick(
        START + CLEAR_TICKS + 3,
        () -> {
          checkCleared(context, player, Hand.OFF_HAND, gun);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.theOtherHandsEmptyGunClicksThenReloads",
      tickLimit = START + 20)
  public void theOtherHandsEmptyGunClicksThenReloads(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = GunKit.gun(GunFixtures.REVOLVER, GunState.EMPTY);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.REVOLVER, IN_FEED));
          player.setStackInHand(Hand.OFF_HAND, gun);
          player.getInventory().insertStack(GunKit.rounds(1));
          GunKit.press(player, Hand.OFF_HAND);
          context.assertFalse(KeyedReloads.reloading(player), "the first use only clicks");
          context.assertEquals(
              clips(player, player, GunChannels.action(Hand.OFF_HAND)),
              List.of("dry_click"),
              "the clip of the first use");
          GunKit.press(player, Hand.OFF_HAND);
          context.assertTrue(KeyedReloads.reloading(player), "the second use reloads");
        });
    context.runAtTick(START + 1, player::stopUsingItem);
    context.runAtTick(
        START + 16,
        () -> {
          context.assertTrue(
              GunComponents.state(gun).chambered(), "the round goes into the other hand's gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.useAimsALoneJammedGun",
      tickLimit = START + 20)
  public void useAimsALoneJammedGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, jammed());
          context.assertEquals(
              HeldGuns.mainUse(player), GunControls.MainUse.AIM, "what use does with a jammed gun");
          GunKit.press(player, Hand.MAIN_HAND);
          context.assertFalse(player.isUsingItem(), "use holds nothing");
          context.assertFalse(PressedClears.clearing(player), "use clears nothing");
          Aims.want(player, true);
        });
    context.runAtTick(
        START + 15,
        () -> {
          context.assertEquals(Aims.share(player), 1.0, "the aim of a jammed gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.aHeldUseThatJamsTheGunClearsNothingUntilPressedAgain",
      tickLimit = START + 2 * CLEAR_TICKS)
  public void aHeldUseThatJamsTheGunClearsNothingUntilPressedAgain(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = GunKit.chambered(GunFixtures.MACHINE_PISTOL, 11);
    GunComponents.set(gun, GunComponents.state(gun).withWear(CLEAN_SHOTS - 2));
    TestPlayers.beforeEachTick(
        player,
        () -> {
          if (context.getTick() > START
              && context.getTick() < START + CLEAR_TICKS
              && !player.isUsingItem()) {
            GunKit.press(player, Hand.OFF_HAND);
          }
        });
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.REVOLVER, IN_FEED));
          player.setStackInHand(Hand.OFF_HAND, gun);
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(
        START + CLEAR_TICKS - 1,
        () -> {
          context.assertEquals(inFeed(gun), 9, "the rounds left after two shots");
          context.assertTrue(GunComponents.state(gun).jammed(), "the third shot jams");
          context.assertFalse(PressedClears.clearing(player), "a held use starts no clear");
          GunKit.press(player, Hand.OFF_HAND);
          context.assertTrue(PressedClears.clearing(player), "a new press clears");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.bothHandsClearAtOnce",
      tickLimit = START + CLEAR_TICKS + 10)
  public void bothHandsClearAtOnce(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack main = jammed();
    final ItemStack off = jammed();
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, main);
          player.setStackInHand(Hand.OFF_HAND, off);
          player.getItemCooldownManager().set(GunFixtures.REVOLVER, 5);
          GunKit.pull(player);
          player.getItemCooldownManager().remove(GunFixtures.REVOLVER);
          GunKit.press(player, Hand.OFF_HAND);
        });
    context.runAtTick(
        START + CLEAR_TICKS + 3,
        () -> {
          checkCleared(context, player, Hand.MAIN_HAND, main);
          checkCleared(context, player, Hand.OFF_HAND, off);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.theSecondUseReloadsAGunWithNoReloadKeyWhileHeld",
      tickLimit = START + 25)
  public void theSecondUseReloadsAGunWithNoReloadKeyWhileHeld(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = GunKit.gun(GunFixtures.MACHINE_PISTOL, GunState.EMPTY);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.REVOLVER, IN_FEED));
          player.setStackInHand(Hand.OFF_HAND, gun);
          player.getInventory().insertStack(GunKit.rounds(12));
          GunKit.press(player, Hand.OFF_HAND);
          GunKit.press(player, Hand.OFF_HAND);
          context.assertFalse(KeyedReloads.reloading(player), "the reload is held, not keyed");
        });
    context.runAtTick(
        START + 22,
        () -> {
          context.assertTrue(GunComponents.state(gun).chambered(), "holding use loads the gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.aMobClearsAPressGunByUsingIt",
      tickLimit = START + CLEAR_TICKS + 10)
  public void aMobClearsAPressGunByUsingIt(final TestContext context) {
    GunKit.isolate();
    final IronGolemEntity mob = GunKit.golem(context, FEET);
    final ItemStack gun = jammed();
    context.runAtTick(
        START,
        () -> {
          mob.setStackInHand(Hand.MAIN_HAND, gun);
          mob.setCurrentHand(Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + CLEAR_TICKS + 3,
        () -> {
          context.assertFalse(GunComponents.state(gun).jammed(), "a mob clears its gun");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.oneHandReloadsWhileTheOtherClears",
      tickLimit = START + CLEAR_TICKS + 10)
  public void oneHandReloadsWhileTheOtherClears(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack main = jammed();
    final ItemStack off = GunKit.gun(GunFixtures.REVOLVER, GunState.EMPTY);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, main);
          player.setStackInHand(Hand.OFF_HAND, off);
          player.getInventory().insertStack(GunKit.rounds(1));
          GunKit.pull(player);
          context.assertTrue(KeyedReloads.start(player), "the other hand's gun reloads");
          context.assertTrue(PressedClears.clearing(player), "the clear carries on");
        });
    context.runAtTick(
        START + CLEAR_TICKS + 3,
        () -> {
          checkCleared(context, player, Hand.MAIN_HAND, main);
          context.assertTrue(GunComponents.state(off).chambered(), "the other gun is loaded");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunPressControlsGameTest.takingTheOtherHandsGunAwayLeavesItJammed",
      tickLimit = START + 2 * CLEAR_TICKS + 5)
  public void takingTheOtherHandsGunAwayLeavesItJammed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = join(context, FEET);
    final ItemStack gun = jammed();
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.REVOLVER, IN_FEED));
          player.setStackInHand(Hand.OFF_HAND, gun);
          GunKit.press(player, Hand.OFF_HAND);
          context.assertTrue(PressedClears.clearing(player), "the clear is running");
        });
    context.runAtTick(START + 5, () -> player.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY));
    context.runAtTick(START + 8, () -> player.setStackInHand(Hand.OFF_HAND, gun));
    context.runAtTick(
        START + 2 * CLEAR_TICKS,
        () -> {
          context.assertFalse(PressedClears.clearing(player), "the clear has stopped");
          context.assertTrue(GunComponents.state(gun).jammed(), "the gun stays jammed");
          TestPlayers.finish(context, player);
        });
  }
}
