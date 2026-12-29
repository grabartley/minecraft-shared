package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.guns.api.GunContents;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunHolder;
import com.grahambartley.shared.guns.api.GunInfo;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunStat;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class GunApiGameTest implements FabricGameTest {

  private static final int START = 20;
  private static final double MOST_SPREAD_SHARE = 0.15;
  private static final Map<UUID, List<ItemStack>> ROUNDS = new ConcurrentHashMap<>();
  private static final Map<UUID, List<GunEvents.Hit>> HITS = new ConcurrentHashMap<>();

  private static final Map<UUID, List<GunEvents.Shot>> LAUNCHED = new ConcurrentHashMap<>();
  private static final Map<UUID, List<ItemStack>> LAST_SHOT = new ConcurrentHashMap<>();

  static {
    GunEvents.FIRED.register(
        shot ->
            ROUNDS.computeIfPresent(
                shot.shooter().getUuid(),
                (shooter, rounds) -> {
                  GunShooting.round(shot.projectile()).ifPresent(rounds::add);
                  return rounds;
                }));
    GunEvents.LAUNCH.register(
        launch ->
            LAUNCHED.containsKey(launch.shooter().getUuid())
                ? Optional.of(new SnowballEntity(EntityType.SNOWBALL, launch.shooter().getWorld()))
                : Optional.empty());
    GunEvents.FIRED.register(
        shot ->
            LAUNCHED.computeIfPresent(
                shot.shooter().getUuid(),
                (shooter, shots) -> {
                  shots.add(shot);
                  return shots;
                }));
    GunEvents.CUE.register(
        (holder, hand, action) ->
            GunKit.heard(LAST_SHOT, holder, holder.getStackInHand(hand).copy()));
    GunEvents.FIRED.register(shot -> GunKit.heard(LAST_SHOT, shot.shooter(), shot.gun().copy()));
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (victim, source, dealt, taken, blocked) -> hear(source));
    ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> hear(source));
  }

  private static void hear(final DamageSource source) {
    GunShooting.hit(source)
        .ifPresent(
            hit ->
                HITS.computeIfPresent(
                    hit.target().getUuid(),
                    (target, hits) -> {
                      hits.add(hit);
                      return hits;
                    }));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aModHandsAMobALoadedGunAndFiresIt",
      tickLimit = START + 10)
  public void aModHandsAMobALoadedGunAndFiresIt(final TestContext context) {
    GunKit.isolate();
    final HuskEntity shooter = context.spawnEntity(EntityType.HUSK, new BlockPos(2, 2, 2));
    shooter.setAiDisabled(true);
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 5));
    final ItemStack gun = new ItemStack(GunFixtures.SERVICE_PISTOL);
    final ItemStack round = new ItemStack(GunFixtures.HOLLOW_POINT_ROUND);
    GunContents.loaded(round, List.of(GunKit.rounds(3))).putIn(gun);
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    final List<ItemStack> fired = new ArrayList<>();
    ROUNDS.put(shooter.getUuid(), fired);
    context.runAtTick(
        START,
        () -> {
          context.assertTrue(
              GunInfo.held(shooter, Hand.MAIN_HAND).orElseThrow().fires(round),
              "the pistol fires the round");
          context.assertTrue(GunShooting.ready(shooter, Hand.MAIN_HAND), "the gun is ready");
          context.assertEquals(
              GunShooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, 0.0F, target),
              GunShooting.Outcome.FIRED,
              "the outcome of the shot");
          ROUNDS.remove(shooter.getUuid());
          context.assertEquals(fired.size(), 1, "the shots heard");
          context.assertTrue(
              fired.getFirst().isOf(GunFixtures.HOLLOW_POINT_ROUND), "the round that was fired");
          context.assertEquals(GunContents.of(gun).count(), 3, "the rounds left in the gun");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aModFiresItsOwnEntityInPlaceOfTheBullet",
      tickLimit = START + 10)
  public void aModFiresItsOwnEntityInPlaceOfTheBullet(final TestContext context) {
    GunKit.isolate();
    final HuskEntity shooter = context.spawnEntity(EntityType.HUSK, new BlockPos(2, 2, 2));
    shooter.setAiDisabled(true);
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 5));
    final ItemStack gun = GunKit.chambered(GunFixtures.SERVICE_PISTOL, 1);
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    final List<GunEvents.Shot> shots = new ArrayList<>();
    LAUNCHED.put(shooter.getUuid(), shots);
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(
              GunShooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, 0.0F, target),
              GunShooting.Outcome.FIRED,
              "the outcome of the shot");
          LAUNCHED.remove(shooter.getUuid());
          context.assertEquals(shots.size(), 1, "the shots heard");
          final GunEvents.Shot shot = shots.getFirst();
          context.assertTrue(
              shot.projectile() instanceof SnowballEntity, "the mod's own entity is fired");
          final ProjectileEntity launched = (ProjectileEntity) shot.projectile();
          context.assertTrue(launched.getOwner() == shooter, "the shooter owns it");
          context.assertTrue(
              context.getWorld().getEntity(launched.getUuid()) == launched, "it is in the world");
          context.assertTrue(
              launched.getPos().distanceTo(shooter.getEyePos()) < 0.2, "it starts at the eye");
          context.assertTrue(
              Math.abs(launched.getVelocity().length() / shot.stats().get(GunStat.SPEED) - 1.0)
                  < MOST_SPREAD_SHARE,
              "it flies at the gun's speed");
          context.assertEquals(GunKit.bullets(context), 0, "the bullets in the air");
          context.assertEquals(GunContents.of(gun).count(), 1, "the rounds left in the gun");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.theShotThatBreaksAGunIsHeardWithTheGun",
      tickLimit = START + 5)
  public void theShotThatBreaksAGunIsHeardWithTheGun(final TestContext context) {
    GunKit.isolate();
    final HuskEntity shooter = context.spawnEntity(EntityType.HUSK, new BlockPos(2, 2, 2));
    shooter.setAiDisabled(true);
    final ItemStack gun = GunKit.chambered(GunFixtures.SERVICE_PISTOL, 0);
    gun.setDamage(gun.getMaxDamage() - 1);
    shooter.setStackInHand(Hand.MAIN_HAND, gun);
    final List<ItemStack> heard = new ArrayList<>();
    LAST_SHOT.put(shooter.getUuid(), heard);
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(
              GunShooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, 0.0F, null),
              GunShooting.Outcome.FIRED,
              "the outcome of the last shot");
          LAST_SHOT.remove(shooter.getUuid());
          context.assertTrue(shooter.getMainHandStack().isEmpty(), "the shot breaks the gun");
          context.assertEquals(heard.size(), 2, "the cue and the shot heard");
          context.assertTrue(
              heard.stream().allMatch(seen -> seen.isOf(GunFixtures.SERVICE_PISTOL)),
              "both are heard with the gun");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aHitIsReadBackWhileItsDamageIsDealt",
      tickLimit = START + 2 * GunKit.FLIGHT_TICKS + 10)
  public void aHitIsReadBackWhileItsDamageIsDealt(final TestContext context) {
    GunKit.isolate();
    final HuskEntity shooter = context.spawnEntity(EntityType.HUSK, new BlockPos(2, 2, 2));
    shooter.setAiDisabled(true);
    final IronGolemEntity target = GunKit.golem(context, new BlockPos(2, 2, 5));
    shooter.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 1));
    HITS.put(target.getUuid(), new ArrayList<>());
    context.runAtTick(
        START,
        () -> {
          target.setHealth(100.0F);
          GunShooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, 0.0F, target);
        });
    context.runAtTick(
        START + GunKit.FLIGHT_TICKS,
        () -> {
          final List<GunEvents.Hit> hits = HITS.get(target.getUuid());
          context.assertEquals(hits.size(), 1, "the hits read back from a hit that hurt");
          final GunEvents.Hit hurt = hits.getFirst();
          context.assertTrue(hurt.shooter() == shooter, "the shooter");
          context.assertTrue(hurt.gun().isOf(GunFixtures.SERVICE_PISTOL), "the gun");
          context.assertEquals(hurt.pellets(), 1, "the pellets");
          context.assertTrue(
              GunShooting.hit(target.getDamageSources().thrown(hurt.bullet(), shooter)).isEmpty(),
              "the hit is gone once its damage has been dealt");
          target.setHealth(1.0F);
          GunShooting.fire(context.getWorld(), shooter, Hand.MAIN_HAND, 0.0F, target);
        });
    context.runAtTick(
        START + 2 * GunKit.FLIGHT_TICKS,
        () -> {
          context.assertTrue(target.isDead(), "the second shot kills");
          context.assertEquals(
              HITS.remove(target.getUuid()).size(), 2, "the hits read back after the kill");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aMobReloadsItsGunAndCanBeStopped",
      tickLimit = START + 70)
  public void aMobReloadsItsGunAndCanBeStopped(final TestContext context) {
    GunKit.isolate();
    final Gunman gunman = new Gunman(context.getWorld());
    gunman.setAiDisabled(true);
    gunman.refreshPositionAndAngles(context.getAbsolutePos(new BlockPos(2, 2, 2)), 0.0F, 0.0F);
    context.getWorld().spawnEntity(gunman);
    final ItemStack gun = new ItemStack(GunFixtures.SERVICE_PISTOL);
    gunman.setStackInHand(Hand.OFF_HAND, gun);
    context.runAtTick(
        START,
        () -> {
          context.assertTrue(
              GunShooting.startReload(gunman, Hand.OFF_HAND), "an empty gun starts reloading");
          context.assertTrue(GunShooting.reloading(gunman), "the mob is reloading");
        });
    context.runAtTick(
        START + 2,
        () -> {
          GunShooting.stopReloading(gunman);
          context.assertFalse(GunShooting.reloading(gunman), "the reload stops");
          context.assertEquals(GunContents.of(gun).count(), 0, "the rounds after stopping");
          context.assertTrue(
              GunShooting.startReload(gunman, Hand.OFF_HAND), "the reload starts again");
        });
    context.runAtTick(
        START + 60,
        () -> {
          context.assertFalse(GunShooting.reloading(gunman), "a full gun is not reloading");
          context.assertEquals(GunContents.of(gun).count(), 12, "the rounds after the reload");
          context.assertTrue(GunShooting.ready(gunman, Hand.OFF_HAND), "the gun is ready");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aMobsGunSettlesAndGetsWetOnItsOwn",
      tickLimit = START + 10)
  public void aMobsGunSettlesAndGetsWetOnItsOwn(final TestContext context) {
    GunKit.isolate();
    final BlockPos water = new BlockPos(5, 2, 5);
    GunKit.well(context, water);
    final HuskEntity dry = armed(context, new BlockPos(2, 2, 2));
    final HuskEntity wet = armed(context, water);
    dry.setOnGround(true);
    context.runAtTick(
        START,
        () -> {
          context.assertEquals(
              Unsteadiness.spread(dry, GunKit.stats(dry, Hand.MAIN_HAND), 1.0),
              1.0F,
              "the spread of a mob that stood still");
          context.assertEquals(GunContents.of(dry.getMainHandStack()).count(), 1, "the dry ball");
          context.assertTrue(wet.isSubmergedInWater(), "the other mob is under water");
          context.assertEquals(GunContents.of(wet.getMainHandStack()).count(), 0, "the wet ball");
          context.complete();
        });
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aMobKnowsTheGunOnItsBack",
      tickLimit = START + 10)
  public void aMobKnowsTheGunOnItsBack(final TestContext context) {
    GunKit.isolate();
    final HuskEntity mob = context.spawnEntity(EntityType.HUSK, new BlockPos(2, 2, 2));
    mob.setAiDisabled(true);
    mob.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
    final ItemStack slung = GunKit.muzzleLoaded(GunFixtures.MUSKETOON, 10, GunFixtures.IRON_SHOT);
    context.runAtTick(
        START,
        () -> {
          context.assertTrue(
              GunShooting.ready(mob, Hand.OFF_HAND, slung), "the slung gun is ready");
          context.assertEquals(
              GunInfo.held(mob, Hand.OFF_HAND, slung).orElseThrow().stats().get(GunStat.CONE),
              14.0,
              "the cone it would have beside the sword");
          context.complete();
        });
  }

  private static HuskEntity armed(final TestContext context, final BlockPos at) {
    final HuskEntity mob = context.spawnEntity(EntityType.HUSK, at);
    mob.setAiDisabled(true);
    mob.setStackInHand(
        Hand.MAIN_HAND,
        GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 20, GunFixtures.IRON_BALL));
    return mob;
  }

  private static final class Gunman extends HuskEntity implements GunHolder {

    private Gunman(final World world) {
      super(EntityType.HUSK, world);
    }

    @Override
    public GunSupply gunSupply() {
      return new GunSupply() {
        @Override
        public boolean has(final Predicate<ItemStack> wanted) {
          return false;
        }

        @Override
        public Optional<ItemStack> take(final Predicate<ItemStack> wanted) {
          return Optional.empty();
        }

        @Override
        public void give(final ItemStack stack) {}

        @Override
        public boolean free() {
          return true;
        }
      };
    }
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aModRaisesAndLowersAPlayersGun",
      tickLimit = TestPlayers.READY + 2 * GunKit.SETTLE_TICKS + 5)
  public void aModRaisesAndLowersAPlayersGun(final TestContext context) {
    GunKit.isolate();
    final ServerPlayerEntity player = TestPlayers.join(context, new BlockPos(2, 2, 2));
    context.runAtTick(
        TestPlayers.READY,
        () -> {
          player.setStackInHand(Hand.MAIN_HAND, GunKit.chambered(GunFixtures.SERVICE_PISTOL, 1));
          context.assertFalse(GunShooting.aiming(player), "the gun starts lowered");
          GunShooting.aim(player, true);
        });
    context.runAtTick(
        TestPlayers.READY + GunKit.SETTLE_TICKS,
        () -> {
          context.assertTrue(GunShooting.aiming(player), "the gun is raised");
          GunShooting.aim(player, false);
        });
    context.runAtTick(
        TestPlayers.READY + 2 * GunKit.SETTLE_TICKS,
        () -> {
          context.assertFalse(GunShooting.aiming(player), "the gun is lowered again");
          TestPlayers.finish(context, player);
        });
  }
}
