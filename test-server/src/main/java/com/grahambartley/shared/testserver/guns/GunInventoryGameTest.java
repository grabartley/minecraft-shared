package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.FittedMods;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import com.grahambartley.shared.guns.state.Stacks;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunInventoryGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int LEFT = 0;
  static final int RIGHT = 1;

  private static final Map<UUID, String> REFUSALS = new ConcurrentHashMap<>();

  static {
    GunEvents.MOD_REFUSED.register(
        (player, gun, mod, reason) -> REFUSALS.put(player.getUuid(), reason.getString()));
  }

  private static ItemStack drop(
      final ServerPlayerEntity player, final ItemStack held, final int button) {
    player.currentScreenHandler.setCursorStack(held);
    player.currentScreenHandler.onSlotClick(
        PlayerScreenHandler.HOTBAR_START + player.getInventory().selectedSlot,
        button,
        SlotActionType.PICKUP,
        player);
    return player.currentScreenHandler.getCursorStack();
  }

  private static ItemStack inMagazineSlot(final ServerPlayerEntity player) {
    return FittedMods.list(player.getMainHandStack()).getOrDefault("magazine", ItemStack.EMPTY);
  }

  private static ItemStack with(final ItemStack gun, final Item mod) {
    GunComponents.set(
        gun, GunComponents.state(gun).withMods(Map.of("magazine", new ItemStack(mod))));
    return gun;
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunInventoryGameTest.roundsDroppedOnAGunLoadIt",
      tickLimit = START + 5)
  public void roundsDroppedOnAGunLoadIt(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND, GunKit.gun(GunFixtures.SERVICE_PISTOL, GunState.EMPTY));
          final ItemStack left = drop(player, GunKit.rounds(20), RIGHT);
          final GunState state = GunComponents.state(player.getMainHandStack());
          context.assertTrue(state.chambered(), "the first round goes in the chamber");
          context.assertEquals(Stacks.count(state.feed()), 12, "the rounds in the magazine");
          context.assertEquals(left.getCount(), 7, "the rounds left on the cursor");
          context.assertEquals(
              drop(player, left, RIGHT).getCount(),
              7,
              "a full gun leaves the rounds on the cursor");
          context.assertTrue(
              player.getMainHandStack().isOf(GunFixtures.SERVICE_PISTOL),
              "the full gun stays in its slot");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunInventoryGameTest.aModDroppedOnAGunSwapsWithTheOneInItsSlot",
      tickLimit = START + 5)
  public void aModDroppedOnAGunSwapsWithTheOneInItsSlot(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 30));
          context.assertTrue(
              drop(player, new ItemStack(GunFixtures.EXTENDED_MAGAZINE), LEFT).isEmpty(),
              "a mod dropped on a free slot is used");
          context.assertTrue(
              inMagazineSlot(player).isOf(GunFixtures.EXTENDED_MAGAZINE), "the mod is fitted");
          final ItemStack back = drop(player, new ItemStack(GunFixtures.DRUM_MAGAZINE), LEFT);
          context.assertTrue(
              inMagazineSlot(player).isOf(GunFixtures.DRUM_MAGAZINE), "the new mod is fitted");
          context.assertTrue(
              back.isOf(GunFixtures.EXTENDED_MAGAZINE), "the old mod is on the cursor");
          final ItemStack stack =
              drop(player, new ItemStack(GunFixtures.EXTENDED_MAGAZINE, 2), LEFT);
          context.assertTrue(
              stack.isOf(GunFixtures.EXTENDED_MAGAZINE) && stack.getCount() == 1,
              "one mod of a stack is fitted and the rest stay on the cursor");
          context.assertEquals(
              player.getInventory().count(GunFixtures.DRUM_MAGAZINE),
              1,
              "the old mod goes to the inventory when the cursor is taken");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunInventoryGameTest.aModThatDoesNotFitIsRefusedWithTheGunsItFits",
      tickLimit = START + 5)
  public void aModThatDoesNotFitIsRefusedWithTheGunsItFits(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 3));
          final ItemStack back = drop(player, new ItemStack(GunFixtures.DRUM_MAGAZINE), LEFT);
          context.assertTrue(back.isOf(GunFixtures.DRUM_MAGAZINE), "the mod stays on the cursor");
          context.assertTrue(inMagazineSlot(player).isEmpty(), "nothing is fitted");
          final String reason = REFUSALS.getOrDefault(player.getUuid(), "");
          context.assertTrue(
              reason.contains(new ItemStack(GunFixtures.SUBMACHINE_GUN).getName().getString()),
              "the refusal names the gun it fits: " + reason);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunInventoryGameTest.swappingAFullDrumGivesBackTheRoundsThatNoLongerFit",
      tickLimit = START + 5)
  public void swappingAFullDrumGivesBackTheRoundsThatNoLongerFit(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              with(GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 60), GunFixtures.DRUM_MAGAZINE));
          final ItemStack back = drop(player, new ItemStack(GunFixtures.EXTENDED_MAGAZINE), LEFT);
          context.assertTrue(back.isOf(GunFixtures.DRUM_MAGAZINE), "the drum is on the cursor");
          context.assertEquals(
              Stacks.count(GunComponents.state(player.getMainHandStack()).feed()),
              45,
              "the rounds left in the gun");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 15, "the rounds given back");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunInventoryGameTest.takingOffADrumGivesBackTheRoundsThatNoLongerFit",
      tickLimit = START + 5)
  public void takingOffADrumGivesBackTheRoundsThatNoLongerFit(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              with(GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 60), GunFixtures.DRUM_MAGAZINE);
          player.setStackInHand(Hand.MAIN_HAND, gun);
          final ItemStack removed = FittedMods.takeOff(player, gun, "magazine");
          context.assertTrue(removed.isOf(GunFixtures.DRUM_MAGAZINE), "the drum comes off");
          context.assertTrue(FittedMods.list(gun).isEmpty(), "the slot is free");
          context.assertEquals(
              Stacks.count(GunComponents.state(gun).feed()), 30, "the rounds left in the gun");
          context.assertEquals(
              player.getInventory().count(GunFixtures.PISTOL_ROUND), 30, "the rounds given back");
          TestPlayers.finish(context, player);
        });
  }
}
