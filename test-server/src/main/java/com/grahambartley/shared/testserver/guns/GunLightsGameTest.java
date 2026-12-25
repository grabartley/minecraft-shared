package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunLight;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.effect.GunLights;
import com.grahambartley.shared.guns.fire.GunBlocks;
import com.grahambartley.shared.guns.network.InteractPayload;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.ServerTickManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.border.WorldBorder;

public final class GunLightsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final int EVENT_WINDOW = 10;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WALL = new BlockPos(2, 3, 7);
  static final BlockPos LIT = WALL.north();
  static final int LIGHT_CHECK = 20;
  static final int WATER_TICKS = 5;

  private static final Map<UUID, List<GunEvents.Light>> LIGHTS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<ItemStack>> IDLE = new ConcurrentHashMap<>();

  static {
    GunEvents.LIGHT.register(light -> GunKit.heard(LIGHTS, light.holder(), light));
    GunEvents.IDLE_INTERACT.register((player, gun) -> GunKit.heard(IDLE, player, gun));
  }

  private static ServerPlayerEntity lightWall(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
          GunLight.turn(player, Hand.MAIN_HAND, true);
        });
    return player;
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.theInteractKeySwitchesAGunLightOnAndOff",
      tickLimit = START + 2 * EVENT_WINDOW + 5)
  public void theInteractKeySwitchesAGunLightOnAndOff(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final List<GunEvents.Light> lights = GunKit.listen(LIGHTS, player);
    final List<ItemStack> idle = GunKit.listen(IDLE, player);
    final HuskEntity husk = GunKit.husk(context, new BlockPos(3, 2, 6), 0.0F);
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
          Interactions.interact(player, InteractPayload.NOTHING);
        });
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.assertEquals(
              context.getBlockState(LIT).getLuminance(), 12, "the light in front of the wall");
          context.assertFalse(lights.isEmpty(), "the light says what it falls on");
          context.assertEquals(
              lights.getLast().block(), context.getAbsolutePos(WALL), "the block it falls on");
          context.assertEquals(lights.getLast().lit(), List.of(husk), "the creatures it lights");
          context.assertTrue(idle.isEmpty(), "switching a light is not an idle key press");
          Interactions.interact(player, InteractPayload.NOTHING);
        });
    context.runAtTick(
        START + 2 * EVENT_WINDOW,
        () -> {
          context.expectBlock(Blocks.AIR, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aMobLightsTheWallWithItsGun",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aMobLightsTheWallWithItsGun(final TestContext context) {
    GunKit.isolate();
    final HuskEntity guard = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          guard.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
          GunLight.turn(guard, Hand.MAIN_HAND, true);
        });
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          guard.discard();
        });
    context.addInstantFinalTask(() -> context.expectBlock(Blocks.AIR, LIT));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aLightLeftWithNobodyHoldingItGoesOut",
      tickLimit = LIGHT_CHECK + 5)
  public void aLightLeftWithNobodyHoldingItGoesOut(final TestContext context) {
    context.setBlockState(LIT, GunBlocks.GUN_LIGHT);
    context
        .getWorld()
        .scheduleBlockTick(context.getAbsolutePos(LIT), GunBlocks.GUN_LIGHT, LIGHT_CHECK);
    context.runAtTick(
        LIGHT_CHECK + 2,
        () -> {
          context.expectBlock(Blocks.AIR, LIT);
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aGunLightInWaterLeavesTheWaterThere",
      tickLimit = START + 2 * EVENT_WINDOW + 5)
  public void aGunLightInWaterLeavesTheWaterThere(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    for (final Direction side : List.of(Direction.EAST, Direction.WEST, Direction.DOWN)) {
      context.setBlockState(LIT.offset(side), Blocks.GLASS);
    }
    context.setBlockState(LIT.north(), Blocks.WATER);
    context.setBlockState(LIT, Blocks.WATER);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.assertTrue(
              context.getBlockState(LIT).getFluidState().isStill(), "the lit water is still water");
          GunLight.turn(player, Hand.MAIN_HAND, false);
        });
    context.runAtTick(
        START + 2 * EVENT_WINDOW,
        () -> {
          context.expectBlock(Blocks.WATER, LIT);
          context.assertTrue(
              context.getBlockState(LIT).getFluidState().isStill(), "the water is a source again");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aBucketTakesTheWaterFromALitSpot",
      tickLimit = 20)
  public void aBucketTakesTheWaterFromALitSpot(final TestContext context) {
    final BlockPos at = context.getAbsolutePos(LIT);
    context.setBlockState(
        LIT, GunBlocks.GUN_LIGHT.getDefaultState().with(Properties.WATERLOGGED, true));
    final ItemStack filled =
        ((FluidDrainable) GunBlocks.GUN_LIGHT)
            .tryDrainFluid(null, context.getWorld(), at, context.getBlockState(LIT));
    context.assertTrue(filled.isOf(Items.WATER_BUCKET), "the bucket is filled");
    context.assertTrue(
        context.getBlockState(LIT).getFluidState().isEmpty(), "no water is left in the lit spot");
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aPortalCanBeLitThroughAGunLight",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aPortalCanBeLitThroughAGunLight(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    for (final BlockPos pos : BlockPos.iterate(LIT.add(-1, -1, 0), LIT.add(2, 3, 0))) {
      context.setBlockState(pos, Blocks.OBSIDIAN);
    }
    for (final BlockPos pos : BlockPos.iterate(LIT, LIT.add(1, 2, 0))) {
      context.setBlockState(pos, Blocks.AIR);
    }
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.setBlockState(LIT.east(), Blocks.FIRE);
          context.expectBlock(Blocks.NETHER_PORTAL, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.theInteractKeySwitchesALightInTheOffHand",
      tickLimit = START + 5)
  public void theInteractKeySwitchesALightInTheOffHand(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.OFF_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
          Interactions.interact(player, InteractPayload.NOTHING);
          context.assertTrue(GunLight.on(player, Hand.OFF_HAND), "the light is switched on");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.theInteractKeySwitchesALightOnABlockThePlayerMayNotTouch",
      tickLimit = START + 5)
  public void theInteractKeySwitchesALightOnABlockThePlayerMayNotTouch(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, SHOOTER);
    final BlockPos lever = SHOOTER.up().south();
    context.setBlockState(lever.south(), Blocks.STONE);
    context.setBlockState(
        lever, Blocks.LEVER.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
          final BlockPos at = context.getAbsolutePos(lever);
          final WorldBorder border = context.getWorld().getWorldBorder();
          final double size = border.getSize();
          border.setSize(1.0);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(at.toCenterPos(), Direction.NORTH, at, false),
                  InteractPayload.NOT_PREDICTED));
          border.setSize(size);
          context.assertFalse(
              context.getBlockState(lever).get(Properties.POWERED), "the lever stays as it was");
          context.assertTrue(GunLight.on(player, Hand.MAIN_HAND), "the light is switched on");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.aMobsLightStaysOnWhileTicksAreFrozen",
      tickLimit = START + EVENT_WINDOW + 5)
  public void aMobsLightStaysOnWhileTicksAreFrozen(final TestContext context) {
    GunKit.isolate();
    final HuskEntity guard = GunKit.husk(context, SHOOTER, Direction.SOUTH.asRotation());
    guard.setStackInHand(Hand.MAIN_HAND, GunKit.pistolFitted(GunFixtures.FLASHLIGHT));
    GunLight.turn(guard, Hand.MAIN_HAND, true);
    context.setBlockState(WALL, Blocks.STONE);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          final ServerTickManager ticks = context.getWorld().getServer().getTickManager();
          ticks.setFrozen(true);
          ticks.step();
          GunLights.settle();
          GunLights.settle();
          ticks.setFrozen(false);
          ticks.step();
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.waterFlowsThroughALitSpot",
      tickLimit = START + EVENT_WINDOW + 3 * WATER_TICKS + 5)
  public void waterFlowsThroughALitSpot(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    final BlockPos source = LIT.east();
    context.setBlockState(LIT.down(), Blocks.GLASS);
    for (final Direction side : Direction.values()) {
      if (side != Direction.UP && side != Direction.WEST) {
        context.setBlockState(source.offset(side), Blocks.GLASS);
      }
    }
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.setBlockState(source, Blocks.WATER);
        });
    context.runAtTick(
        START + EVENT_WINDOW + 3 * WATER_TICKS,
        () -> {
          context.expectBlock(Blocks.WATER, LIT);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunLightsGameTest.fireCanBeLitWhereAGunLightFalls",
      tickLimit = START + EVENT_WINDOW + 5)
  public void fireCanBeLitWhereAGunLightFalls(final TestContext context) {
    final ServerPlayerEntity player = lightWall(context);
    context.setBlockState(LIT.down(), Blocks.STONE);
    context.runAtTick(
        START + EVENT_WINDOW,
        () -> {
          context.expectBlock(GunBlocks.GUN_LIGHT, LIT);
          context.useStackOnBlock(
              player, new ItemStack(Items.FLINT_AND_STEEL), LIT.down(2), Direction.UP);
          context.expectBlock(Blocks.FIRE, LIT);
          TestPlayers.finish(context, player);
        });
  }
}
