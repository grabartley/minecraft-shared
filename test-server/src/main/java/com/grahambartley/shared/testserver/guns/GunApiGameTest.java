package com.grahambartley.shared.testserver.guns;

import com.grahambartley.shared.guns.api.GunContents;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunInfo;
import com.grahambartley.shared.guns.api.GunShooting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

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
}
