package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.control.Aims;
import com.grahambartley.shared.guns.control.Interactions;
import com.grahambartley.shared.guns.item.HeldGuns;
import com.grahambartley.shared.guns.network.InteractPayload;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.state.GunComponents;
import com.grahambartley.shared.guns.state.GunState;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class GunControlsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final BlockPos FEET = new BlockPos(2, 2, 2);
  static final BlockPos DOOR = new BlockPos(2, 2, 4);
  static final int BURST_RIFLE_AIM_TICKS = 6;
  static final double BURST_RIFLE_AIMED_SPEED = 0.6;

  private static final Set<UUID> IDLE = Collections.synchronizedSet(new HashSet<>());

  static {
    GunEvents.IDLE_INTERACT.register((player, gun) -> IDLE.add(player.getUuid()));
  }

  private static ItemStack pistol() {
    return GunKit.magazineFed(GunFixtures.SERVICE_PISTOL, GunFixtures.SERVICE_MAGAZINE, 11);
  }

  private static void door(final TestContext context) {
    final BlockState lower = Blocks.OAK_DOOR.getDefaultState();
    context.setBlockState(DOOR, lower);
    context.setBlockState(DOOR.up(), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
  }

  private static boolean open(final TestContext context) {
    return context.getBlockState(DOOR).get(DoorBlock.OPEN);
  }

  private static ArmorStandEntity armoredStand(final TestContext context, final BlockPos pos) {
    final ArmorStandEntity stand = context.spawnEntity(EntityType.ARMOR_STAND, pos);
    stand.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
    stand.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    stand.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
    stand.equipStack(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    return stand;
  }

  private static long piecesTaken(final ArmorStandEntity stand) {
    return Stream.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
        .filter(slot -> stand.getEquippedStack(slot).isEmpty())
        .count();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.usingAGunOnADoorLeavesItShut",
      tickLimit = START + 5)
  public void usingAGunOnADoorLeavesItShut(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    door(context);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          ClientActions.useOn(context, player, DOOR, Direction.NORTH);
          context.assertFalse(open(context), "a door used with a gun in hand stays shut");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyOpensADoorAndKeepsTheGun",
      tickLimit = START + 5)
  public void theInteractKeyOpensADoorAndKeepsTheGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    door(context);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          player.setStackInHand(Hand.MAIN_HAND, gun);
          final BlockPos door = context.getAbsolutePos(DOOR);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(Vec3d.ofCenter(door), Direction.NORTH, door, false), 1));
          context.assertTrue(open(context), "the interact key opens the door");
          context.assertTrue(player.getMainHandStack() == gun, "the gun stays in the hand");
          context.assertFalse(IDLE.contains(player.getUuid()), "a used door is not idle");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyOnNothingCallsTheIdleHook",
      tickLimit = START + 5)
  public void theInteractKeyOnNothingCallsTheIdleHook(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          Interactions.interact(player, InteractPayload.NOTHING);
          context.assertTrue(IDLE.contains(player.getUuid()), "the idle hook hears the key");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.attackingWithAGunBreaksNoBlock",
      tickLimit = START + 5)
  public void attackingWithAGunBreaksNoBlock(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, TestPlayerSpec.at(FEET).creative());
    final BlockPos stone = new BlockPos(2, 2, 3);
    context.setBlockState(stone, Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.networkHandler.onPlayerAction(
              new PlayerActionC2SPacket(
                  PlayerActionC2SPacket.Action.START_DESTROY_BLOCK,
                  context.getAbsolutePos(stone),
                  Direction.NORTH,
                  1));
          context.expectBlock(Blocks.STONE, stone);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.attackingWithAGunHurtsNoCreature",
      tickLimit = START + 5)
  public void attackingWithAGunHurtsNoCreature(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final IronGolemEntity golem = GunKit.golem(context, new BlockPos(2, 2, 4));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.networkHandler.onPlayerInteractEntity(
              PlayerInteractEntityC2SPacket.attack(golem, false));
          context.assertEquals(
              golem.getHealth(), golem.getMaxHealth(), "the health of a creature hit with a gun");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.aimingTakesTheAimTimeAndSlowsTheHolder",
      tickLimit = START + 15)
  public void aimingTakesTheAimTimeAndSlowsTheHolder(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final double[] hipSpeed = new double[1];
    context.runAtTick(
        START - 1,
        () ->
            player.setStackInHand(
                Hand.MAIN_HAND,
                GunKit.magazineFed(GunFixtures.BURST_RIFLE, GunFixtures.SMG_MAGAZINE, 29)));
    context.runAtTick(
        START,
        () -> {
          hipSpeed[0] = player.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
          Aims.want(player, true);
          context.assertEquals(Aims.share(player), 0.0, "the aim the moment it is wanted");
        });
    context.runAtTick(
        START + BURST_RIFLE_AIM_TICKS - 2,
        () -> {
          final double share = Aims.share(player);
          context.assertTrue(share > 0.0 && share < 1.0, "the aim part way up: " + share);
        });
    context.runAtTick(
        START + BURST_RIFLE_AIM_TICKS + 1,
        () -> {
          context.assertEquals(Aims.share(player), 1.0, "the aim once the aim time has passed");
          final double ratio =
              player.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) / hipSpeed[0];
          context.assertTrue(
              Math.abs(ratio - BURST_RIFLE_AIMED_SPEED) < 1.0E-6,
              "an aiming holder moves at 0.6 of the hip speed: " + ratio);
          player.setSprinting(true);
        });
    context.runAtTick(
        START + BURST_RIFLE_AIM_TICKS + 3,
        () -> {
          context.assertFalse(player.isSprinting(), "an aiming holder cannot sprint");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.aGunInEachHandNeverAims",
      tickLimit = START + 15)
  public void aGunInEachHandNeverAims(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.setStackInHand(
              Hand.OFF_HAND,
              GunKit.gun(
                  GunFixtures.REVOLVER,
                  GunState.EMPTY.withChamber(new ItemStack(GunFixtures.PISTOL_ROUND))));
          context.assertTrue(HeldGuns.dual(player), "a one-handed gun in each hand is dual");
          Aims.want(player, true);
        });
    context.runAtTick(
        START + 10,
        () -> {
          context.assertEquals(Aims.share(player), 0.0, "the aim with a gun in each hand");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.anEmptyGunClicksOnTheFirstPullAndReloadsOnTheSecond",
      tickLimit = START + 5)
  public void anEmptyGunClicksOnTheFirstPullAndReloadsOnTheSecond(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(
              Hand.MAIN_HAND,
              GunKit.gun(
                  GunFixtures.SERVICE_PISTOL,
                  GunState.EMPTY.withMagazine(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 0))));
          player.getInventory().insertStack(GunKit.magazine(GunFixtures.SERVICE_MAGAZINE, 12));
          GunKit.pull(player);
          context.assertFalse(KeyedReloads.reloading(player), "the first pull only clicks");
          GunKit.pull(player);
          context.assertTrue(KeyedReloads.reloading(player), "the second pull starts a reload");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyWaitsForAPendingTeleport",
      tickLimit = START + 5)
  public void theInteractKeyWaitsForAPendingTeleport(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    door(context);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          player.networkHandler.requestTeleport(
              player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
          ReceivedPackets.forget(player);
          final BlockPos door = context.getAbsolutePos(DOOR);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(Vec3d.ofCenter(door), Direction.NORTH, door, false), 1));
          context.assertFalse(open(context), "a door stays shut while a teleport is pending");
          context.assertFalse(IDLE.contains(player.getUuid()), "a refused use is not idle");
          context.assertTrue(
              ReceivedPackets.ofType(player, BlockUpdateS2CPacket.class).stream()
                  .anyMatch(update -> update.getPos().equals(door)),
              "the player is sent the door as it really is");
          ClientActions.confirmTeleports(player);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyRefusesAHitFarFromTheBlock",
      tickLimit = START + 5)
  public void theInteractKeyRefusesAHitFarFromTheBlock(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    door(context);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          final BlockPos door = context.getAbsolutePos(DOOR);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(
                      Vec3d.ofCenter(door).add(0.0, 0.0, -2.0), Direction.NORTH, door, false),
                  1));
          context.assertFalse(open(context), "a hit two blocks from the door leaves it shut");
          context.assertFalse(IDLE.contains(player.getUuid()), "a refused use is not idle");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyTakesArmorFromAStandAndKeepsTheGun",
      tickLimit = START + 5)
  public void theInteractKeyTakesArmorFromAStandAndKeepsTheGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final ArmorStandEntity stand = armoredStand(context, new BlockPos(2, 2, 3));
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          player.setStackInHand(Hand.MAIN_HAND, gun);
          Interactions.interact(
              player, InteractPayload.entity(stand.getId(), stand.getPos().add(0.0, 1.0, 0.0)));
          context.assertTrue(player.getMainHandStack() == gun, "the gun stays in the hand");
          context.assertEquals(piecesTaken(stand), 1L, "pieces taken from the stand");
          context.assertTrue(
              player.getInventory().main.stream()
                  .anyMatch(stack -> stack.getItem() instanceof ArmorItem),
              "the taken piece lands in the inventory");
          context.assertFalse(IDLE.contains(player.getUuid()), "a used stand is not idle");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.theInteractKeyLeavesAStandOutOfReachAlone",
      tickLimit = START + 5)
  public void theInteractKeyLeavesAStandOutOfReachAlone(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    final ArmorStandEntity stand = armoredStand(context, new BlockPos(7, 2, 7));
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          Interactions.interact(
              player, InteractPayload.entity(stand.getId(), stand.getPos().add(0.0, 1.0, 0.0)));
          context.assertEquals(piecesTaken(stand), 0L, "pieces taken from a stand out of reach");
          context.assertFalse(IDLE.contains(player.getUuid()), "a refused use is not idle");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.aTriggerPullOnAJammedGunStillLetsUseClearIt",
      tickLimit = START + 30)
  public void aTriggerPullOnAJammedGunStillLetsUseClearIt(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = pistol();
          GunComponents.set(gun, GunComponents.state(gun).withJammed(true));
          player.setStackInHand(Hand.MAIN_HAND, gun);
          GunKit.pull(player);
          context.assertFalse(
              player.getItemCooldownManager().isCoolingDown(gun.getItem()),
              "a pull on a jammed gun starts no cooldown");
          GunKit.press(player, Hand.MAIN_HAND);
        });
    context.runAtTick(
        START + 25,
        () -> {
          context.assertFalse(
              GunComponents.state(player.getMainHandStack()).jammed(),
              "use after the pull clears the jam");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunControlsGameTest.aRefusedInteractKeyUseIsAcknowledgedSoTheClientRollsBack",
      tickLimit = START + 5)
  public void aRefusedInteractKeyUseIsAcknowledgedSoTheClientRollsBack(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, FEET);
    door(context);
    context.runAtTick(
        START,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, pistol());
          final BlockPos door = context.getAbsolutePos(DOOR);
          Interactions.interact(
              player,
              InteractPayload.block(
                  new BlockHitResult(
                      Vec3d.ofCenter(door).add(0.0, 0.0, -2.0), Direction.NORTH, door, false),
                  7));
          context.assertFalse(open(context), "a refused use leaves the door shut");
          context.assertEquals(
              ClientActions.sequenceToAcknowledge(player),
              7,
              "the sequence the server acknowledges");
          TestPlayers.finish(context, player);
        });
  }
}
