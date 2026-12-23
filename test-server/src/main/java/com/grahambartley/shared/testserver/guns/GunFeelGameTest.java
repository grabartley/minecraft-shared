package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.data.GunOverrides;
import com.grahambartley.shared.guns.data.ImpactKind;
import com.grahambartley.shared.guns.fire.Impacts;
import com.grahambartley.shared.guns.fire.Shooting;
import com.grahambartley.shared.guns.network.CasingPayload;
import com.grahambartley.shared.guns.network.FlashPayload;
import com.grahambartley.shared.guns.network.HitMarkPayload;
import com.grahambartley.shared.guns.network.ShakePayload;
import com.grahambartley.shared.guns.reload.KeyedReloads;
import com.grahambartley.shared.guns.rule.HitMark;
import com.grahambartley.shared.guns.state.GunComponents;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class GunFeelGameTest implements FabricGameTest {

  static final int START = TestPlayers.READY;
  static final BlockPos SHOOTER = new BlockPos(2, 2, 1);
  static final BlockPos WATCHER = new BlockPos(6, 2, 1);
  static final BlockPos TARGET = new BlockPos(2, 2, 7);
  static final BlockPos WALL = new BlockPos(2, 3, 7);
  static final Identifier NEAR_SHOT = Identifier.ofVanilla("entity.firework_rocket.blast");
  static final Identifier FAR_SHOT = Identifier.ofVanilla("entity.firework_rocket.blast_far");
  static final Identifier NEAR_MISS = own("near_miss");
  static final int HALF_A_PUMP = 8;
  static final float BLAST_POWER = 1.0F;

  private static Identifier own(final String path) {
    return Identifier.of("gb_guns", path);
  }

  private static ServerPlayerEntity join(final TestContext context, final BlockPos at) {
    return TestPlayers.join(
        context,
        TestPlayerSpec.at(at)
            .facing(Direction.SOUTH)
            .declaring(
                FlashPayload.ID.id(),
                CasingPayload.ID.id(),
                HitMarkPayload.ID.id(),
                ShakePayload.ID.id()));
  }

  private static ItemStack pistol() {
    return GunKit.chambered(GunFixtures.SERVICE_PISTOL, 0);
  }

  private static GunOverrides straight() {
    return GunKit.straight(GunFixtures.SERVICE_PISTOL);
  }

  private static void shoot(
      final TestContext context, final ServerPlayerEntity shooter, final ItemStack gun) {
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    context.assertEquals(
        Shooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, gun, 0.0F, null),
        GunShooting.Outcome.FIRED,
        "the outcome of a clean loaded shot");
  }

  private static void shootAt(
      final TestContext context,
      final ServerPlayerEntity shooter,
      final LivingEntity target,
      final double height) {
    final Box body = target.getBoundingBox();
    shooter.lookAt(
        EntityAnchorArgumentType.EntityAnchor.EYES,
        new Vec3d(body.getCenter().x, body.minY + body.getLengthY() * height, body.minZ));
    shoot(context, shooter, pistol());
  }

  private static List<Identifier> heard(final ServerPlayerEntity player) {
    return ReceivedPackets.ofType(player, PlaySoundS2CPacket.class).stream()
        .map(packet -> packet.getSound().value().getId())
        .toList();
  }

  private static Optional<Float> volume(final ServerPlayerEntity player, final Identifier sound) {
    return ReceivedPackets.ofType(player, PlaySoundS2CPacket.class).stream()
        .filter(packet -> packet.getSound().value().getId().equals(sound))
        .map(PlaySoundS2CPacket::getVolume)
        .findFirst();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aShotFlashesShakesAndThrowsItsCasing",
      tickLimit = START + 5)
  public void aShotFlashesShakesAndThrowsItsCasing(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity watcher = join(context, WATCHER);
    context.runAtTick(
        START,
        () -> {
          shoot(context, shooter, pistol());
          for (final ServerPlayerEntity player : List.of(shooter, watcher)) {
            context.assertEquals(
                ReceivedPackets.payloads(player, FlashPayload.class),
                List.of(
                    new FlashPayload(
                        shooter.getId(),
                        true,
                        own("textures/effect/muzzle_flash.png"),
                        Optional.of(new Vec3d(8.0, 8.5, -1.0)),
                        0.4F)),
                "the flash shown");
            context.assertEquals(
                ReceivedPackets.payloads(player, CasingPayload.class),
                List.of(
                    new CasingPayload(
                        shooter.getId(),
                        true,
                        GunFixtures.PISTOL_CASING,
                        own("casing"),
                        1,
                        0,
                        false)),
                "the casing thrown out");
          }
          context.assertEquals(
              ReceivedPackets.payloads(shooter, ShakePayload.class).size(),
              1,
              "the shooter shakes");
          context.assertEquals(
              ReceivedPackets.payloads(watcher, ShakePayload.class),
              List.of(),
              "the shakes of the one who only watches");
          TestPlayers.finish(context, shooter, watcher);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aFlashHiderOrSuppressorTakesTheFlashAway",
      tickLimit = START + 5)
  public void aFlashHiderOrSuppressorTakesTheFlashAway(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          shoot(context, shooter, GunKit.fitted(pistol(), GunFixtures.FLASH_HIDER));
          shoot(context, shooter, GunKit.fitted(pistol(), GunFixtures.SUPPRESSOR));
          context.assertEquals(
              ReceivedPackets.payloads(shooter, FlashPayload.class), List.of(), "the flashes");
          context.assertEquals(
              ReceivedPackets.payloads(shooter, CasingPayload.class).size(), 2, "the casings");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aPumpThrowsTheCasingAsItIsRacked",
      tickLimit = START + 5)
  public void aPumpThrowsTheCasingAsItIsRacked(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final ItemStack gun = new ItemStack(GunFixtures.PUMP_SHOTGUN);
          GunComponents.set(
              gun, GunComponents.state(gun).withChamber(new ItemStack(GunFixtures.IRON_SHOT)));
          shoot(context, shooter, gun);
          final CasingPayload casing =
              ReceivedPackets.payloads(shooter, CasingPayload.class).getFirst();
          context.assertEquals(casing.item(), GunFixtures.SHOT_CASING, "the casing");
          context.assertEquals(casing.delay(), HALF_A_PUMP, "the ticks until it is thrown out");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aRevolverDropsItsCasingsWhenItIsReloaded",
      tickLimit = START + 10)
  public void aRevolverDropsItsCasingsWhenItIsReloaded(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final ItemStack revolver = GunKit.chambered(GunFixtures.REVOLVER, 2);
          shoot(context, shooter, revolver);
          shoot(context, shooter, revolver);
          context.assertEquals(
              ReceivedPackets.payloads(shooter, CasingPayload.class),
              List.of(),
              "the casings thrown out by the shots");
          shooter.getInventory().insertStack(GunKit.rounds(8));
          context.assertTrue(KeyedReloads.start(shooter), "the reload key starts a reload");
        });
    context.runAtTick(
        START + 5,
        () -> {
          context.assertEquals(
              ReceivedPackets.payloads(shooter, CasingPayload.class),
              List.of(
                  new CasingPayload(
                      shooter.getId(), true, GunFixtures.PISTOL_CASING, own("casing"), 2, 0, true)),
              "the casings the reload drops");
          context.assertEquals(
              GunComponents.state(shooter.getMainHandStack()).spent(), 0, "the casings left in it");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.theShooterIsToldOfAHitAHeadshotAndAKill",
      tickLimit = START + 3 * GunKit.FLIGHT_TICKS + 5)
  public void theShooterIsToldOfAHitAHeadshotAndAKill(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final IronGolemEntity[] golem = new IronGolemEntity[1];
    context.runAtTick(
        START,
        () -> {
          golem[0] = GunKit.golem(context, TARGET);
          shootAt(context, shooter, golem[0], 0.5);
        });
    context.runAtTick(START + GunKit.FLIGHT_TICKS, () -> shootAt(context, shooter, golem[0], 0.9));
    context.runAtTick(
        START + 2 * GunKit.FLIGHT_TICKS,
        () -> {
          golem[0].setHealth(1.0F);
          shootAt(context, shooter, golem[0], 0.5);
        });
    context.runAtTick(
        START + 3 * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              ReceivedPackets.payloads(shooter, HitMarkPayload.class),
              List.of(
                  new HitMarkPayload(HitMark.HIT, own("hit")),
                  new HitMarkPayload(HitMark.HEADSHOT, own("headshot")),
                  new HitMarkPayload(HitMark.KILL, own("kill"))),
              "the marks of the three shots");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.aHitThatATotemSavesStillMarks",
      tickLimit = START + 5)
  public void aHitThatATotemSavesStillMarks(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, SHOOTER.south(3));
    context.runAtTick(
        START,
        () -> {
          golem.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
          golem.setHealth(1.0F);
          strike(context, shooter, golem);
          context.assertTrue(
              golem.isAlive() && golem.getHealth() + golem.getAbsorptionAmount() > 1.0F,
              "the totem leaves it with more than it had");
          assertMark(context, shooter, HitMark.HIT);
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.aHitThatTakesNoHealthMarksNothing",
      tickLimit = START + 5)
  public void aHitThatTakesNoHealthMarksNothing(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final IronGolemEntity golem = GunKit.golem(context, SHOOTER.south(3));
    context.runAtTick(
        START,
        () -> {
          golem.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 4));
          final float health = golem.getHealth();
          strike(context, shooter, golem);
          context.assertTrue(golem.hurtTime > 0, "the shot reaches the golem");
          context.assertEquals(golem.getHealth(), health, "health of a golem nothing can harm");
          context.assertTrue(
              ReceivedPackets.payloads(shooter, HitMarkPayload.class).isEmpty(),
              "it marks nothing");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.theShotThatFellsADragonIsAKill",
      tickLimit = START + 5)
  public void theShotThatFellsADragonIsAKill(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          final EnderDragonEntity dragon =
              context.spawnEntity(EntityType.ENDER_DRAGON, SHOOTER.south(5));
          dragon.setAiDisabled(true);
          for (final EnderDragonPart part : dragon.getBodyParts()) {
            part.setPosition(dragon.getPos());
          }
          dragon.setHealth(1.0F);
          strike(context, shooter, dragon);
          assertMark(context, shooter, HitMark.KILL);
          dragon.discard();
          TestPlayers.finish(context, shooter);
        });
  }

  private static void strike(
      final TestContext context, final ServerPlayerEntity shooter, final LivingEntity target) {
    GunKit.fire(
        context,
        shooter,
        GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_SHOT),
        target);
  }

  private static void assertMark(
      final TestContext context, final ServerPlayerEntity shooter, final HitMark mark) {
    context.assertEquals(
        ReceivedPackets.payloads(shooter, HitMarkPayload.class).stream()
            .map(HitMarkPayload::mark)
            .toList(),
        List.of(mark),
        "the marks shown");
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.aVolleyThatHitsWithManyPelletsMarksOnce",
      tickLimit = START + 5)
  public void aVolleyThatHitsWithManyPelletsMarksOnce(final TestContext context) {
    GunKit.isolate(GunKit.override(GunOverrides.NONE, GunFixtures.MUSKETOON, GunStat.CONE, 0.0));
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          GunKit.fire(
              context,
              shooter,
              GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 9, GunFixtures.IRON_SHOT),
              GunKit.golem(context, SHOOTER.south(3)));
          context.assertEquals(
              ReceivedPackets.payloads(shooter, HitMarkPayload.class).size(),
              1,
              "the marks of one volley");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = FabricGameTest.EMPTY_STRUCTURE,
      batchId = "GunFeelGameTest.everyMaterialHasItsOwnImpact")
  public void everyMaterialHasItsOwnImpact(final TestContext context) {
    final Map<Block, Optional<ImpactKind>> kinds =
        Map.ofEntries(
            Map.entry(Blocks.STONE, Optional.of(ImpactKind.STONE)),
            Map.entry(Blocks.DEEPSLATE_BRICKS, Optional.of(ImpactKind.STONE)),
            Map.entry(Blocks.OAK_PLANKS, Optional.of(ImpactKind.WOOD)),
            Map.entry(Blocks.CHEST, Optional.of(ImpactKind.WOOD)),
            Map.entry(Blocks.IRON_BLOCK, Optional.of(ImpactKind.METAL)),
            Map.entry(Blocks.IRON_BARS, Optional.of(ImpactKind.METAL)),
            Map.entry(Blocks.CUT_COPPER, Optional.of(ImpactKind.METAL)),
            Map.entry(Blocks.GLASS, Optional.of(ImpactKind.GLASS)),
            Map.entry(Blocks.GLASS_PANE, Optional.of(ImpactKind.GLASS)),
            Map.entry(Blocks.DIRT, Optional.of(ImpactKind.DIRT)),
            Map.entry(Blocks.SAND, Optional.of(ImpactKind.DIRT)),
            Map.entry(Blocks.WHITE_WOOL, Optional.empty()));
    kinds.forEach(
        (block, kind) ->
            context.assertEquals(
                Impacts.kind(block.getDefaultState()), kind, "the impact on " + block));
    context.complete();
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aShotAtMetalRingsRicochetsAndSparks",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aShotAtMetalRingsRicochetsAndSparks(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.setBlockState(WALL, Blocks.IRON_BLOCK);
    context.runAtTick(START, () -> shoot(context, shooter, pistol()));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<Identifier> heard = heard(shooter);
          context.assertTrue(
              heard.containsAll(List.of(own("impact.metal"), own("impact.ricochet"))),
              "the sounds of a shot at metal: " + heard);
          context.assertTrue(
              ReceivedPackets.ofType(shooter, ParticleS2CPacket.class).stream()
                  .anyMatch(packet -> packet.getParameters() == ParticleTypes.ELECTRIC_SPARK),
              "metal gives off sparks");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aShotIntoWaterSplashesOnce",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aShotIntoWaterSplashesOnce(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    GunKit.well(context, SHOOTER.south(3));
    context.runAtTick(
        START,
        () -> {
          context.setBlockState(SHOOTER.south(3).up(), Blocks.WATER);
          shoot(context, shooter, pistol());
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              heard(shooter).stream().filter(own("impact.water")::equals).count(),
              1L,
              "the splashes of one shot");
          TestPlayers.finish(context, shooter);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.aPassingShotCracksForThoseItNearlyHits",
      tickLimit = START + GunKit.FLIGHT_TICKS + 5)
  public void aPassingShotCracksForThoseItNearlyHits(final TestContext context) {
    GunKit.isolate(straight());
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity near = join(context, new BlockPos(4, 2, 20));
    final ServerPlayerEntity behind = join(context, new BlockPos(4, 2, 48));
    context.setBlockState(new BlockPos(2, 3, 30), Blocks.STONE);
    context.runAtTick(START, () -> shoot(context, shooter, pistol()));
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          context.assertEquals(
              heard(near).stream().filter(NEAR_MISS::equals).count(), 1L, "the cracks it hears");
          context.assertFalse(heard(shooter).contains(NEAR_MISS), "the shooter hears no crack");
          context.assertFalse(
              heard(behind).contains(NEAR_MISS), "a shot that stopped is not heard");
          TestPlayers.finish(context, shooter, near, behind);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.aBlastShakesOnlyThoseNearIt",
      tickLimit = START + 5)
  public void aBlastShakesOnlyThoseNearIt(final TestContext context) {
    final ServerPlayerEntity near = join(context, new BlockPos(2, 2, 4));
    final ServerPlayerEntity far = join(context, new BlockPos(2, 2, 40));
    context.runAtTick(
        START,
        () -> {
          final Vec3d at = context.getAbsolute(new Vec3d(2.5, 2.5, 1.5));
          context
              .getWorld()
              .createExplosion(null, at.x, at.y, at.z, BLAST_POWER, World.ExplosionSourceType.NONE);
          context.assertEquals(
              ReceivedPackets.payloads(near, ShakePayload.class).size(), 1, "the near shakes");
          context.assertEquals(
              ReceivedPackets.payloads(far, ShakePayload.class).size(), 0, "the far shakes");
          TestPlayers.finish(context, near, far);
        });
  }

  @GameTest(
      templateName = GunKit.LANE,
      batchId = "GunFeelGameTest.farShotsTakeOverBeyond32Blocks",
      tickLimit = START + 5)
  public void farShotsTakeOverBeyond32Blocks(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    final ServerPlayerEntity between = join(context, new BlockPos(2, 2, 17));
    final ServerPlayerEntity far = join(context, new BlockPos(2, 2, 40));
    context.runAtTick(
        START,
        () -> {
          shoot(context, shooter, pistol());
          final Identifier echo = own("echo.enclosed");
          context.assertTrue(
              volume(shooter, NEAR_SHOT).orElseThrow() > 0.9F
                  && volume(shooter, echo).orElseThrow() > 0.9F,
              "the shooter hears the near shot and the echo off the roof");
          context.assertTrue(
              volume(between, NEAR_SHOT).isPresent() && volume(between, FAR_SHOT).isPresent(),
              "a listener between hears some of each");
          context.assertEquals(volume(far, FAR_SHOT), Optional.of(1.0F), "the far shot far away");
          context.assertEquals(volume(far, NEAR_SHOT), Optional.empty(), "the near shot far away");
          TestPlayers.finish(context, shooter, between, far);
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunFeelGameTest.aShotUnderOpenSkyHasALongTail",
      skyAccess = true,
      tickLimit = START + 5)
  public void aShotUnderOpenSkyHasALongTail(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity shooter = join(context, SHOOTER);
    context.runAtTick(
        START,
        () -> {
          shoot(context, shooter, pistol());
          context.assertTrue(heard(shooter).contains(own("echo.open")), "the tail in the open");
          context.assertFalse(heard(shooter).contains(own("echo.enclosed")), "the echo of a roof");
          TestPlayers.finish(context, shooter);
        });
  }
}
