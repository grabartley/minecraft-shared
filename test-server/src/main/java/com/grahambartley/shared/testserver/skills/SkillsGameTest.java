package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.api.ExperienceGain;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.SkillData;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

public final class SkillsGameTest implements FabricGameTest {

  private static final double FIRST_POINT = 200.0;

  private static void expectHealth(
      final TestContext context,
      final ServerPlayerEntity player,
      final float health,
      final float most,
      final String when) {
    context.assertEquals(player.getMaxHealth(), most, "the most health " + when);
    context.assertEquals(player.getHealth(), health, "the health " + when);
  }

  private static void learn(
      final TestContext context, final ServerPlayerEntity player, final Identifier skill) {
    context.assertEquals(
        PlayerSkills.learn(player, skill), Optional.empty(), "the refusal of " + skill);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "SkillsGameTest.theFixturesAreSound")
  public void theFixturesAreSound(final TestContext context) {
    final SkillData data = SkillData.of(context.getWorld());
    context.assertEquals(data.problems(), List.of(), "the problems in the skill data");
    context.assertEquals(data.trees().size(), 6, "the trees of both mods");
    context.assertEquals(data.skills().size(), 16, "the skills of both mods");
    context.complete();
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.progressIsKeptThroughDeathAndRejoining")
  public void progressIsKeptThroughDeathAndRejoining(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    PlayerSkills.addExperience(player, CrewSkills.POOL, FIRST_POINT + 50.5);
    PlayerSkills.givePoints(player, CrewSkills.POOL, 3);
    learn(context, player, CrewSkills.THICK_SKIN);
    learn(context, player, CrewSkills.SOFT_STEP);
    final PoolProgress before = PlayerSkills.progress(player, CrewSkills.POOL);
    context.assertEquals(before.earned(), 1, "the points earned");
    context.assertEquals(before.experience(), 50.5, "the experience over");
    context.assertEquals(before.free(), 2, "the points left");
    player.kill();
    final ServerPlayerEntity respawned = ClientActions.respawn(player);
    context.assertEquals(
        PlayerSkills.progress(respawned, CrewSkills.POOL), before, "the progress after death");
    expectHealth(context, respawned, 24.0F, 24.0F, "after death");
    TestPlayers.leave(respawned);
    final ServerPlayerEntity returned =
        TestPlayers.join(context, TestPlayerSpec.at(SkillsKit.STAND).withId(player.getUuid()));
    context.assertEquals(
        PlayerSkills.progress(returned, CrewSkills.POOL), before, "the progress after rejoining");
    expectHealth(context, returned, 24.0F, 24.0F, "after rejoining");
    context.assertEquals(
        PlayerSkills.value(returned, CrewSkills.QUIET_STEPS), 0.25, "the value after rejoining");
    TestPlayers.finish(context, returned);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.healthIsKeptComingBackFromTheEnd")
  public void healthIsKeptComingBackFromTheEnd(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    PlayerSkills.givePoints(player, CrewSkills.POOL, 1);
    learn(context, player, CrewSkills.THICK_SKIN);
    player.setHealth(23.0F);
    player.notInAnyWorld = true;
    player.networkHandler.onClientStatus(
        new ClientStatusC2SPacket(ClientStatusC2SPacket.Mode.PERFORM_RESPAWN));
    final ServerPlayerEntity returned = player.networkHandler.player;
    expectHealth(context, returned, 23.0F, 24.0F, "after coming back");
    TestPlayers.finish(context, returned);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.aClientCannotLearnASkillItMayNotHave",
      tickLimit = 20)
  public void aClientCannotLearnASkillItMayNotHave(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    ReceivedPackets.forget(player);
    SkillsKit.ask(player, CrewSkills.SOFT_STEP, 1);
    PlayerSkills.givePoints(player, CrewSkills.POOL, 3);
    PlayerSkills.givePoints(player, CovenSkills.NIGHT, 3);
    SkillsKit.ask(player, CrewSkills.STILL_AIR, 1);
    SkillsKit.ask(player, CrewSkills.SOFT_STEP, 2);
    SkillsKit.ask(player, CovenSkills.CLAWS, 1);
    SkillsKit.ask(player, CovenSkills.id("night/missing"), 1);
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL).learned(), List.of(), "nothing learned");
    SkillsKit.ask(player, CrewSkills.SOFT_STEP, 1);
    SkillsKit.ask(player, CrewSkills.SOFT_STEP, 1);
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL).rank(CrewSkills.SOFT_STEP),
        1,
        "the rank after asking twice for the first");
    CovenSkills.setNight(player, true);
    SkillsKit.ask(player, CovenSkills.CLAWS, 1);
    SkillsKit.ask(player, CovenSkills.LONG_CLAWS, 1);
    CrewSkills.setOn(player, false);
    SkillsKit.ask(player, CrewSkills.STILL_AIR, 1);
    context.assertEquals(
        ReceivedPackets.actionBarKeys(player),
        List.of(
                LearnRefusal.TOO_FEW_POINTS,
                LearnRefusal.NEEDS_SKILL,
                LearnRefusal.NEEDS_RANK_BEFORE,
                LearnRefusal.TREE_CLOSED,
                LearnRefusal.UNKNOWN_SKILL,
                LearnRefusal.ALREADY_LEARNED,
                CovenSkills.NEEDS_STAGE,
                LearnRefusal.SWITCHED_OFF)
            .stream()
            .map(LearnRefusal::translationKey)
            .toList(),
        "the reasons shown");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.modifiersAreAppliedReplacedAndRemoved")
  public void modifiersAreAppliedReplacedAndRemoved(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    PlayerSkills.givePoints(player, CrewSkills.POOL, 2);
    learn(context, player, CrewSkills.THICK_SKIN);
    context.assertEquals(player.getMaxHealth(), 24.0F, "the most health with rank 1");
    learn(context, player, CrewSkills.THICK_SKIN);
    context.assertEquals(player.getMaxHealth(), 28.0F, "rank 2 replaces rank 1");
    player.setHealth(28.0F);
    PlayerSkills.takePoints(player, CrewSkills.POOL, 1);
    context.assertEquals(player.getMaxHealth(), 24.0F, "the most health with rank 2 taken away");
    PlayerSkills.forgetAll(player, CrewSkills.POOL);
    context.assertEquals(player.getMaxHealth(), 20.0F, "the most health with nothing learned");
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL).free(), 1, "the points given back");
    context.runAtTick(
        SkillsKit.LOAD + 1,
        () -> {
          expectHealth(context, player, 20.0F, 20.0F, "once the game has caught up");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.switchingOffStopsEffectsAndKeepsProgress")
  public void switchingOffStopsEffectsAndKeepsProgress(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    PlayerSkills.givePoints(player, CrewSkills.POOL, 3);
    learn(context, player, CrewSkills.THICK_SKIN);
    learn(context, player, CrewSkills.SOFT_STEP);
    final PoolProgress before = PlayerSkills.progress(player, CrewSkills.POOL);
    CrewSkills.setOn(player, false);
    context.runAtTick(
        SkillsKit.LOAD + 1,
        () -> {
          context.assertEquals(player.getMaxHealth(), 20.0F, "the most health while off");
          context.assertEquals(
              PlayerSkills.value(player, CrewSkills.QUIET_STEPS), 0.0, "the value while off");
          context.assertEquals(
              PlayerSkills.addExperience(player, CrewSkills.POOL, 1000.0),
              0,
              "the points paid while off");
          context.assertEquals(
              PlayerSkills.progress(player, CrewSkills.POOL), before, "the progress while off");
          CrewSkills.setOn(player, true);
        });
    context.runAtTick(
        SkillsKit.LOAD + 3,
        () -> {
          context.assertEquals(player.getMaxHealth(), 24.0F, "the most health once on again");
          context.assertEquals(
              PlayerSkills.value(player, CrewSkills.QUIET_STEPS), 0.25, "the value once on again");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.aClosedTreeStopsWorkingAndPoolsStayApart")
  public void aClosedTreeStopsWorkingAndPoolsStayApart(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    CovenSkills.setNight(player, true);
    PlayerSkills.givePoints(player, CovenSkills.NIGHT, 1);
    learn(context, player, CovenSkills.CLAWS);
    final double withClaws = player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
    context.assertEquals(withClaws, 3.0, "the damage with claws");
    context.assertEquals(
        PlayerSkills.progress(player, CovenSkills.DAY).free(), 0, "the other pool's points");
    CovenSkills.setNight(player, false);
    context.runAtTick(
        SkillsKit.LOAD + 1,
        () -> {
          context.assertEquals(
              player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE),
              1.0,
              "the damage once the tree is closed");
          context.assertTrue(
              PlayerSkills.progress(player, CovenSkills.NIGHT).owns(CovenSkills.CLAWS),
              "the claws are kept");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "SkillsGameTest.threeTreesShareOneCappedPool")
  public void threeTreesShareOneCappedPool(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    context.assertEquals(
        PlayerSkills.addExperience(player, CrewSkills.POOL, 1.0e6),
        CrewSkills.POINTS_TO_FILL,
        "the points for every skill");
    learn(context, player, CrewSkills.SOFT_STEP);
    learn(context, player, CrewSkills.SOFT_STEP);
    learn(context, player, CrewSkills.STILL_AIR);
    learn(context, player, CrewSkills.SILVER_TONGUE);
    learn(context, player, CrewSkills.THICK_SKIN);
    context.assertEquals(
        PlayerSkills.values(player, CrewSkills.QUIET_STEPS),
        List.of(0.5, 0.125),
        "each skill's own number");
    context.assertEquals(
        PlayerSkills.value(player, CrewSkills.QUIET_STEPS), 0.625, "the numbers together");
    context.assertEquals(
        PlayerSkills.addExperience(player, CrewSkills.POOL, 1.0e6), 0, "the points past the cap");
    context.assertEquals(
        PlayerSkills.gainExperience(player, CrewSkills.POOL, 1.0e6),
        ExperienceGain.NONE,
        "the experience kept past the cap");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.aModHearsOfEverythingThatHappens")
  public void aModHearsOfEverythingThatHappens(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    PlayerSkills.addExperience(player, CrewSkills.POOL, 10.0);
    context.assertEquals(
        PlayerSkills.gainExperience(player, CrewSkills.POOL, FIRST_POINT),
        new ExperienceGain(FIRST_POINT, 1),
        "the gain");
    learn(context, player, CrewSkills.SOFT_STEP);
    PlayerSkills.forgetAll(player, CrewSkills.POOL);
    context.assertEquals(
        CrewSkills.told(player),
        List.of(
            "gained 10.0 in gb_test_crew:crew",
            "gained 200.0 in gb_test_crew:crew",
            "earned 1 in gb_test_crew:crew",
            "learned gb_test_crew:shadow/soft_step 1 in gb_test_crew:shadow",
            "forgot [gb_test_crew:shadow/soft_step]"),
        "what the mod heard");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.onlyAnOperatorCanUseTheCommands")
  public void onlyAnOperatorCanUseTheCommands(final TestContext context) {
    final ServerPlayerEntity operator =
        TestPlayers.join(context, TestPlayerSpec.at(SkillsKit.STAND).operator());
    final ServerPlayerEntity player = SkillsKit.join(context);
    final String name = player.getGameProfile().getName();
    ClientActions.command(player, "gb_test_crew skills points " + name + " 5");
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL), PoolProgress.EMPTY, "a player's own try");
    ClientActions.command(operator, "gb_test_crew skills points " + name + " 5");
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL),
        PoolProgress.EMPTY.withGiven(5),
        "the points given");
    learn(context, player, CrewSkills.SOFT_STEP);
    ClientActions.command(player, "gb_test_crew skills reset " + name);
    context.assertTrue(
        PlayerSkills.progress(player, CrewSkills.POOL).owns(CrewSkills.SOFT_STEP),
        "the skill after a player's own try");
    ClientActions.command(operator, "gb_test_crew skills reset " + name);
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL),
        PoolProgress.EMPTY.withGiven(5),
        "the points after a reset");
    TestPlayers.finish(context, operator, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsGameTest.aClearedPlayerStartsOverAndKeepsWhatTheyLearnNext")
  public void aClearedPlayerStartsOverAndKeepsWhatTheyLearnNext(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    final PoolProgress fresh = PlayerSkills.progress(player, CovenSkills.DAY);
    PlayerSkills.givePoints(player, CovenSkills.DAY, 5);
    learn(context, player, CovenSkills.STAKES);
    PlayerSkills.clear(player, CovenSkills.DAY);
    context.assertEquals(
        PlayerSkills.progress(player, CovenSkills.DAY), fresh, "the progress once cleared");
    PlayerSkills.update(player, CovenSkills.DAY, progress -> PoolProgress.EMPTY.withGiven(5));
    learn(context, player, CovenSkills.STAKES);
    TestPlayers.leave(player);
    final ServerPlayerEntity returned =
        TestPlayers.join(context, TestPlayerSpec.at(SkillsKit.STAND).withId(player.getUuid()));
    context.assertTrue(
        PlayerSkills.progress(returned, CovenSkills.DAY).owns(CovenSkills.STAKES),
        "the skill learned after starting over");
    TestPlayers.finish(context, returned);
  }
}
