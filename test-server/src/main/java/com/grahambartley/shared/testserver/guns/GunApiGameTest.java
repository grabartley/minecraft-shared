package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.api.GunContents;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunHolder;
import com.grahambartley.shared.guns.api.GunInfo;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.api.GunSupply;
import com.grahambartley.shared.guns.fire.Unsteadiness;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class GunApiGameTest implements FabricGameTest {

  private static final int START = 20;
  private static final Map<UUID, List<ItemStack>> ROUNDS = new ConcurrentHashMap<>();

  static {
    GunEvents.FIRED.register(
        shot ->
            ROUNDS.computeIfPresent(
                shot.shooter().getUuid(),
                (shooter, rounds) -> {
                  GunShooting.round(shot.projectile()).ifPresent(rounds::add);
                  return rounds;
                }));
  }

  @GameTest(
      templateName = GunKit.ARENA,
      batchId = "GunApiGameTest.aModHandsAMobALoadedGunAndFiresIt",
      tickLimit = START + 10)
  public void aModHandsAMobALoadedGunAndFiresIt(final TestContext context) {
    GunKit.isolate();
    final SkeletonEntity shooter = context.spawnEntity(EntityType.SKELETON, new BlockPos(2, 2, 2));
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
    final SkeletonEntity dry = armed(context, new BlockPos(2, 2, 2));
    final SkeletonEntity wet = armed(context, water);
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

  private static SkeletonEntity armed(final TestContext context, final BlockPos at) {
    final SkeletonEntity mob = context.spawnEntity(EntityType.SKELETON, at);
    mob.setAiDisabled(true);
    mob.setStackInHand(
        Hand.MAIN_HAND,
        GunKit.muzzleLoaded(GunFixtures.WHEELLOCK_PISTOL, 20, GunFixtures.IRON_BALL));
    return mob;
  }

  private static final class Gunman extends ZombieEntity implements GunHolder {

    private Gunman(final World world) {
      super(world);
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
}
