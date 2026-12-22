package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.control.ControlHints;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class GunHintGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int READ = START + ControlHints.PAGE_TICKS + 5;
  static final int AGAIN = READ + ControlHints.PAGE_TICKS + 10;

  private static List<String> hints(final ServerPlayerEntity player) {
    return ReceivedPackets.actionBarKeys(player).stream()
        .filter(key -> key.startsWith("hint.gb_guns."))
        .toList();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunHintGameTest.theFirstGunHeldShowsItsControlsOnce",
      tickLimit = AGAIN + 5)
  public void theFirstGunHeldShowsItsControlsOnce(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        START,
        () -> {
          ReceivedPackets.forget(player);
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 3));
        });
    context.runAtTick(
        READ,
        () -> {
          final List<String> shown = hints(player);
          context.assertTrue(
              shown.equals(List.of("hint.gb_guns.shooting", "hint.gb_guns.handling")),
              "each page once, in order: " + shown);
          ReceivedPackets.forget(player);
          player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        });
    context.runAtTick(
        READ + 5,
        () ->
            player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SUBMACHINE_GUN, 3)));
    context.runAtTick(
        AGAIN,
        () -> {
          context.assertTrue(hints(player).isEmpty(), "the controls are never shown again");
          TestPlayers.finish(context, player);
        });
  }
}
