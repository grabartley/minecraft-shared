package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PowerEnd;
import com.grahambartley.shared.skills.power.PowerCuePayload;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class LastingPowersGameTest implements FabricGameTest {

  private static final int LAST_TICKS = 60;
  private static final int COOLDOWN_TICKS = 200;

  private static ServerPlayerEntity shrouded(final TestContext context) {
    final ServerPlayerEntity player =
        TestPlayers.join(
            context,
            TestPlayerSpec.at(SkillsKit.STAND)
                .declaring(PowerCuePayload.ID.id())
                .withoutJoinProtection());
    SkillsKit.teach(context, player, CrewSkills.SHROUD);
    context.assertEquals(
        PlayerPowers.use(player, CrewSkills.SHROUD), Optional.empty(), "the refusal");
    context.assertTrue(player.isInvisible(), "the power works");
    context.assertEquals(
        PlayerPowers.lastingTicks(player, CrewSkills.SHROUD), LAST_TICKS, "the ticks it lasts");
    return player;
  }

  private static void expectEnded(
      final TestContext context, final ServerPlayerEntity player, final PowerEnd why) {
    context.assertFalse(PlayerPowers.isLasting(player, CrewSkills.SHROUD), "the power goes on");
    context.assertFalse(player.isInvisible(), "the power still works");
    context.assertEquals(
        CrewSkills.told(player).stream().filter(told -> told.startsWith("shroud")).toList(),
        List.of("shroud ended: " + why),
        "how often it ended, and why");
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "LastingPowersGameTest.itEndsWhenItsTimeIsUp",
      tickLimit = LAST_TICKS + 20)
  public void itEndsWhenItsTimeIsUp(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    final long end = context.getWorld().getTime() + LAST_TICKS;
    context.runAtEveryTick(
        () -> {
          if (context.getWorld().getTime() < end) {
            context.assertTrue(
                PlayerPowers.isLasting(player, CrewSkills.SHROUD), "it lasts its whole time");
          }
        });
    context.runAtTick(
        SkillsKit.LOAD + LAST_TICKS + 2,
        () -> {
          expectEnded(context, player, PowerEnd.TIME);
          context.assertEquals(
              ReceivedPackets.payloads(player, PowerCuePayload.class),
              List.of(
                  new PowerCuePayload(CrewSkills.SHROUD_CUE, CrewSkills.SHROUD, true, LAST_TICKS),
                  new PowerCuePayload(CrewSkills.SHROUD_CUE, CrewSkills.SHROUD, false, 0)),
              "the cue started once and ended once");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "LastingPowersGameTest.itEndsOnDeath")
  public void itEndsOnDeath(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    player.kill();
    expectEnded(context, player, PowerEnd.DEATH);
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "LastingPowersGameTest.itEndsOnLeaving")
  public void itEndsOnLeaving(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    TestPlayers.leave(player);
    expectEnded(context, player, PowerEnd.LEFT);
    final ServerPlayerEntity returned =
        TestPlayers.join(context, TestPlayerSpec.at(SkillsKit.STAND).withId(player.getUuid()));
    context.assertFalse(returned.isInvisible(), "it works after rejoining");
    context.assertFalse(PlayerPowers.isLasting(returned, CrewSkills.SHROUD), "it goes on");
    TestPlayers.finish(context, returned);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "LastingPowersGameTest.usingItAgainEndsItEvenWhileItCoolsDown")
  public void usingItAgainEndsItEvenWhileItCoolsDown(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    context.assertEquals(
        PlayerPowers.use(player, CrewSkills.SHROUD), Optional.empty(), "the refusal");
    expectEnded(context, player, PowerEnd.ASKED);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.SHROUD), COOLDOWN_TICKS, "the cooldown");
    context.assertFalse(PlayerPowers.end(player, CrewSkills.SHROUD), "there was more to end");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "LastingPowersGameTest.itEndsWhenTheSkillIsForgotten")
  public void itEndsWhenTheSkillIsForgotten(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    PlayerSkills.forgetAll(player, CrewSkills.POOL);
    context.runAtTick(
        SkillsKit.LOAD + 2,
        () -> {
          expectEnded(context, player, PowerEnd.LOST);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "LastingPowersGameTest.aModCanChangeHowLongItLasts")
  public void aModCanChangeHowLongItLasts(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    context.assertTrue(
        PlayerPowers.setLastingTicks(player, CrewSkills.SHROUD, 3), "the power lasts");
    context.assertFalse(
        PlayerPowers.setLastingTicks(player, CrewSkills.DASH, 3), "a power that does not last");
    context.runAtTick(
        SkillsKit.LOAD + 5,
        () -> {
          expectEnded(context, player, PowerEnd.TIME);
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "LastingPowersGameTest.itGoesOnAfterComingBackFromTheEnd")
  public void itGoesOnAfterComingBackFromTheEnd(final TestContext context) {
    final ServerPlayerEntity player = shrouded(context);
    player.notInAnyWorld = true;
    player.networkHandler.onClientStatus(
        new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN));
    final ServerPlayerEntity returned = player.networkHandler.player;
    context.assertTrue(returned != player, "the game made the player anew");
    context.assertEquals(
        PlayerPowers.lastingTicks(returned, CrewSkills.SHROUD), LAST_TICKS, "the ticks left");
    context.runAtTick(
        SkillsKit.LOAD + 5,
        () -> {
          context.assertTrue(returned.isInvisible(), "the power works on the new one");
          PlayerPowers.end(returned, CrewSkills.SHROUD);
          expectEnded(context, returned, PowerEnd.ASKED);
          TestPlayers.finish(context, returned);
        });
  }
}
