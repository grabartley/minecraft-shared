package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.TracerPayload;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class GunEffectsGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final float NEARLY_DEAD = 3.0F;
  static final int TOO_HUNGRY_TO_HEAL = 10;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 6);
  static final BlockPos WALL = new BlockPos(2, 3, 7);
  static final int MUSKETOON_PELLETS = 10;

  private static final Map<UUID, List<GunEvents.Shot>> SHOTS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<Entity>> SUBDUED = new ConcurrentHashMap<>();

  static {
    GunEvents.FIRED.register(shot -> GunKit.heard(SHOTS, shot.shooter(), shot));
    GunEvents.SUBDUED.register(
        (target, source) -> GunKit.heard(SUBDUED, target, source.getAttacker()));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aNonLethalRoundLeavesAMobAtOneHealthAndSaysSo",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aNonLethalRoundLeavesAMobAtOneHealthAndSaysSo(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    golem.setHealth(NEARLY_DEAD);
    final List<Entity> subduedBy = GunKit.listen(SUBDUED, golem);
    context.runAtTick(
        START,
        () -> GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.RUBBER_ROUND), golem));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(golem.isAlive(), "a non-lethal round does not kill");
          context.assertEquals(golem.getHealth(), 1.0F, "the health it leaves");
          context.assertEquals(subduedBy, List.of(shooter), "who subdued the golem");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aTracerSaysSoWhenFiredAndIsShownToOthers",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aTracerSaysSoWhenFiredAndIsShownToOthers(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.TRACER_ROUND), golem);
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.PISTOL_ROUND), golem);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              shots.stream().map(GunEvents.Shot::tracer).toList(),
              List.of(true, false),
              "which of the two shots was a tracer");
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertFalse(shown.isEmpty(), "the watcher is shown the tracer");
          context.assertTrue(
              golem.getBoundingBox().expand(0.1).contains(shown.getLast().ends().getLast()),
              "the tracer ends on what it hit: " + shown.getLast());
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theShotThatBreaksASuppressedGunIsStillSuppressed",
      tickLimit = START + 5)
  public void theShotThatBreaksASuppressedGunIsStillSuppressed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    final ItemStack gun = GunKit.pistolFitted(GunFixtures.SUPPRESSOR);
    gun.setDamage(gun.getMaxDamage() - 1);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, gun, golem);
          context.assertTrue(shooter.getMainHandStack().isEmpty(), "the shot breaks the gun");
          context.assertEquals(
              shots.stream().map(shot -> shot.stats().flag(GunStat.SUPPRESSED)).toList(),
              List.of(true),
              "whether the shot was suppressed");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.theShotThatWearsOutASuppressorIsStillSuppressed",
      tickLimit = START + 5)
  public void theShotThatWearsOutASuppressorIsStillSuppressed(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    final List<GunEvents.Shot> shots = GunKit.listen(SHOTS, shooter);
    final ItemStack gun = GunKit.pistolFitted(GunFixtures.SUPPRESSOR);
    final ItemStack suppressor = new ItemStack(GunFixtures.SUPPRESSOR);
    suppressor.setDamage(suppressor.getMaxDamage() - 1);
    GunComponents.set(gun, GunComponents.state(gun).withMods(Map.of("muzzle", suppressor)));
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(context, shooter, gun, golem);
          context.assertTrue(
              GunComponents.state(gun).mods().get("muzzle").isOf(GunFixtures.WORN_SUPPRESSOR),
              "the shot wears the suppressor out");
          context.assertEquals(
              shots.stream().map(shot -> shot.stats().flag(GunStat.SUPPRESSED)).toList(),
              List.of(true),
              "whether the shot was suppressed");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aNonLethalRoundLeavesAPlayerTheirTotem",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aNonLethalRoundLeavesAPlayerTheirTotem(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity target =
        TestPlayers.join(context, TestPlayerSpec.at(TARGET).withoutJoinProtection());
    context.runAtTick(
        START,
        () -> {
          context.getWorld().getServer().setPvpEnabled(true);
          target.setHealth(NEARLY_DEAD);
          target.getHungerManager().setFoodLevel(TOO_HUNGRY_TO_HEAL);
          target.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
          GunKit.fire(context, shooter, GunKit.pistolWith(GunFixtures.RUBBER_ROUND), target);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.getWorld().getServer().setPvpEnabled(false);
          context.assertEquals(target.getHealth(), 1.0F, "the health it leaves");
          context.assertTrue(
              target.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING), "the totem is not spent");
          TestPlayers.finish(context, shooter, target);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aVolleyOfTracersDrawsEveryPellet",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aVolleyOfTracersDrawsEveryPellet(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, TARGET);
    context.runAtTick(
        START,
        () ->
            GunKit.fire(
                context,
                shooter,
                GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND),
                golem));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertEquals(shown.size(), 1, "the tracers sent for one volley");
          context.assertEquals(
              shown.getFirst().ends().size(), MUSKETOON_PELLETS, "the paths it draws");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aPiercingRoundFliesThroughACreatureAndStopsAtTheWall",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aPiercingRoundFliesThroughACreatureAndStopsAtTheWall(final TestContext context) {
    GunKit.isolate(GunKit.straight(GunFixtures.SERVICE_PISTOL));
    final ServerPlayerEntity shooter = TestPlayers.join(context, SHOOTER);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    final IronGolemEntity golem = GunKit.golem(context, new BlockPos(2, 2, 3));
    for (final BlockPos wall : List.of(WALL, WALL.down())) {
      context.setBlockState(wall.north(2), Blocks.GLASS);
      context.setBlockState(wall, Blocks.STONE);
    }
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = GunKit.pistolWith(GunFixtures.TRACER_ROUND);
          gun.addEnchantment(
              context
                  .getWorld()
                  .getRegistryManager()
                  .get(RegistryKeys.ENCHANTMENT)
                  .entryOf(Enchantments.PIERCING),
              1);
          GunKit.fire(context, shooter, gun, golem);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<TracerPayload> shown = ReceivedPackets.payloads(watcher, TracerPayload.class);
          context.assertTrue(
              golem.getHealth() < golem.getMaxHealth(), "the round hits the creature");
          context.assertTrue(
              shown.stream().allMatch(line -> line.ends().getFirst().z > line.from().z),
              "every part of the tracer runs away from the shooter: " + shown);
          context.assertEquals(
              shown.getLast().ends().getFirst().z,
              (double) context.getAbsolutePos(WALL).getZ(),
              "where the tracer ends");
          for (final Block passed : List.of(Blocks.GLASS, Blocks.STONE)) {
            context.assertTrue(
                ReceivedPackets.ofType(watcher, ParticleS2CPacket.class).stream()
                    .anyMatch(
                        packet ->
                            packet.getParameters() instanceof BlockStateParticleEffect chips
                                && chips.getBlockState().isOf(passed)),
                "the round chips " + passed);
          }
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunEffectsGameTest.aVolleyOfTracersAtAWallIsDrawnForwards",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aVolleyOfTracersAtAWallIsDrawnForwards(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter =
        TestPlayers.join(context, TestPlayerSpec.at(SHOOTER).facing(Direction.SOUTH));
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(WATCHER).declaring(TracerPayload.ID.id()));
    context.setBlockState(SHOOTER.up().south(), Blocks.STONE);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun =
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.TRACER_ROUND);
          shooter.setStackInHand(Hand.MAIN_HAND, gun);
          Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final TracerPayload shown =
              ReceivedPackets.payloads(watcher, TracerPayload.class).getFirst();
          context.assertTrue(
              shown.ends().stream().allMatch(end -> end.z > shown.from().z),
              "every line runs from the gun to the wall: " + shown);
          TestPlayers.finish(context, shooter, watcher);
        });
  }
}
