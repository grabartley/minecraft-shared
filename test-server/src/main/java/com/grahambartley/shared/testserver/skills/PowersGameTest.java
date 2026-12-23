package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipPlay;
import com.grahambartley.shared.animation.api.PlayerClips;
import com.grahambartley.shared.gametest.ClientActions;
import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.PowerRefusal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class PowersGameTest implements FabricGameTest {

  private static final BlockPos CLOSE_BY = SkillsKit.STAND.south(2);
  private static final List<String> PROMPT =
      List.of("gb_test_crew.send.where", EntityType.HUSK.getTranslationKey());
  private static final int LEVELS = 10;
  private static final int CHOICE_TICKS = 20;
  private static final int CAST_TICKS = 10;

  private static ServerPlayerEntity crew(final TestContext context, final Identifier... powers) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    SkillsKit.teach(context, player, powers);
    player.setExperienceLevel(LEVELS);
    ReceivedPackets.forget(player);
    return player;
  }

  private static void press(final ServerPlayerEntity player, final Identifier power) {
    SkillsKit.press(
        player,
        CrewSkills.POOL,
        PlayerPowers.bar(player, CrewSkills.POOL).slotOf(power).orElseThrow());
  }

  private static void expectUnused(
      final TestContext context,
      final ServerPlayerEntity player,
      final Identifier power,
      final String when) {
    context.assertEquals(PlayerPowers.cooldownTicks(player, power), 0, "the cooldown " + when);
    context.assertEquals(player.experienceLevel, LEVELS, "the levels " + when);
    context.assertFalse(
        CrewSkills.told(player).contains("used " + power), "the power was used " + when);
  }

  private static void expectShown(
      final TestContext context, final ServerPlayerEntity player, final PowerRefusal... reasons) {
    context.assertEquals(
        ReceivedPackets.actionBarKeys(player),
        Stream.of(reasons).map(PowerRefusal::translationKey).toList(),
        "the reasons shown");
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aClientCannotUseAPowerItDoesNotHaveOnThatSlot")
  public void aClientCannotUseAPowerItDoesNotHaveOnThatSlot(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH);
    SkillsKit.place(player, CrewSkills.POOL, 0, CrewSkills.SLAM);
    SkillsKit.press(player, CrewSkills.POOL, 0);
    SkillsKit.press(player, CrewSkills.POOL, 0);
    SkillsKit.press(player, CrewSkills.POOL, PowerBar.SLOTS);
    SkillsKit.press(player, CrewSkills.POOL, -1);
    SkillsKit.press(player, CovenSkills.NIGHT, 1);
    SkillsKit.place(player, CrewSkills.POOL, 1, null);
    SkillsKit.press(player, CrewSkills.POOL, 1);
    expectShown(
        context,
        player,
        PowerRefusal.NO_POWER,
        PowerRefusal.NOT_ON_BAR,
        PowerRefusal.NOT_ON_BAR,
        PowerRefusal.UNKNOWN_SLOT,
        PowerRefusal.UNKNOWN_SLOT,
        PowerRefusal.NOT_ON_BAR,
        PowerRefusal.NOT_ON_BAR);
    context.assertEquals(
        PlayerPowers.use(player, CrewSkills.SLAM),
        Optional.of(PowerRefusal.NO_POWER),
        "a power nobody taught the player");
    expectUnused(context, player, CrewSkills.DASH, "off the bar");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aRefusedPowerCostsNothingAndStartsNoCooldown")
  public void aRefusedPowerCostsNothingAndStartsNoCooldown(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.SEND);
    CrewPowers.tieHands(player, true);
    player.setExperienceLevel(0);
    press(player, CrewSkills.SEND);
    CrewPowers.tieHands(player, false);
    press(player, CrewSkills.SEND);
    player.setExperienceLevel(LEVELS);
    press(player, CrewSkills.SEND);
    expectShown(
        context, player, CrewPowers.HANDS_TIED, CrewPowers.TOO_FEW_LEVELS, CrewPowers.NOBODY);
    expectUnused(context, player, CrewSkills.SEND, "after three refusals");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aUsedPowerTakesItsCostAndCoolsDown")
  public void aUsedPowerTakesItsCostAndCoolsDown(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH);
    final ServerPlayerEntity watcher =
        TestPlayers.join(context, TestPlayerSpec.at(CLOSE_BY).withoutJoinProtection());
    ReceivedPackets.forget(watcher);
    press(player, CrewSkills.DASH);
    context.assertEquals(player.experienceLevel, LEVELS - 2, "the levels left");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 100, "the cooldown in ticks");
    context.assertTrue(player.getVelocity().horizontalLength() > 1.0, "the player was pushed");
    context.assertTrue(
        CrewSkills.told(player).contains("used " + CrewSkills.DASH), "the mod heard of it");
    context.assertEquals(
        PlayerClips.playing(player, ClipChannel.ACTION).map(ClipPlay::clip),
        Optional.of(new Clip(Identifier.of(CrewSkills.NAMESPACE, "powers"), "throw")),
        "the clip that plays");
    for (final ServerPlayerEntity listener : List.of(player, watcher)) {
      context.assertEquals(
          ReceivedPackets.ofType(listener, PlaySoundS2CPacket.class).stream()
              .filter(
                  sound -> sound.getSound().value().getId().getPath().equals("entity.breeze.jump"))
              .count(),
          1L,
          "the sounds heard");
    }
    CrewPowers.tieHands(player, true);
    press(player, CrewSkills.DASH);
    expectShown(context, player, PowerRefusal.COOLING_DOWN);
    context.assertEquals(player.experienceLevel, LEVELS - 2, "the levels after a second try");
    TestPlayers.finish(context, player, watcher);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowersGameTest.aSkillShortensCooldowns")
  public void aSkillShortensCooldowns(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH, CrewSkills.SILVER_TONGUE);
    press(player, CrewSkills.DASH);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 50, "the cooldown cut in half");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.cooldownsGoOnThroughDeathAndRejoining")
  public void cooldownsGoOnThroughDeathAndRejoining(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH);
    press(player, CrewSkills.DASH);
    final long readyAt = context.getWorld().getTime() + 100;
    player.kill();
    final ServerPlayerEntity respawned = ClientActions.respawn(player);
    context.assertEquals(
        context.getWorld().getTime() + PlayerPowers.cooldownTicks(respawned, CrewSkills.DASH),
        readyAt,
        "when the power is ready, after death");
    TestPlayers.leave(respawned);
    context.runAtTick(
        SkillsKit.LOAD + 5,
        () -> {
          final ServerPlayerEntity returned =
              TestPlayers.join(
                  context, TestPlayerSpec.at(SkillsKit.STAND).withId(player.getUuid()));
          final int left = PlayerPowers.cooldownTicks(returned, CrewSkills.DASH);
          context.assertTrue(left < 100, "the cooldown went on while away");
          context.assertEquals(
              context.getWorld().getTime() + left,
              readyAt,
              "when the power is ready, after rejoining");
          TestPlayers.finish(context, returned);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aTwoUsePowerActsOnTheSecondUse",
      skyAccess = true)
  public void aTwoUsePowerActsOnTheSecondUse(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.SEND);
    final HuskEntity husk = SkillsKit.husk(context, CLOSE_BY);
    press(player, CrewSkills.SEND);
    context.assertEquals(ReceivedPackets.actionBarKeys(player), PROMPT, "the prompt");
    expectUnused(context, player, CrewSkills.SEND, "after the first use");
    player.setPitch(-90.0F);
    ReceivedPackets.forget(player);
    press(player, CrewSkills.SEND);
    expectShown(context, player, CrewPowers.NO_PLACE);
    expectUnused(context, player, CrewSkills.SEND, "after a second use with no place");
    player.setPitch(90.0F);
    press(player, CrewSkills.SEND);
    context.assertTrue(husk.squaredDistanceTo(player) < 0.01, "the husk was sent there");
    context.assertEquals(player.experienceLevel, LEVELS - 1, "the levels left");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.SEND), 40, "the cooldown in ticks");
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowersGameTest.aFirstChoiceRunsOut")
  public void aFirstChoiceRunsOut(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.SEND);
    final HuskEntity husk = SkillsKit.husk(context, CLOSE_BY);
    player.setPitch(90.0F);
    press(player, CrewSkills.SEND);
    context.runAtTick(
        SkillsKit.LOAD + CHOICE_TICKS + 1,
        () -> {
          expectUnused(context, player, CrewSkills.SEND, "once the time is up");
          ReceivedPackets.forget(player);
          press(player, CrewSkills.SEND);
          context.assertEquals(
              ReceivedPackets.actionBarKeys(player), PROMPT, "the next use is a first use again");
          context.assertTrue(husk.squaredDistanceTo(player) > 1.0, "the husk stayed");
          expectUnused(context, player, CrewSkills.SEND, "after a new first use");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aCastPowerActsAtTheEndOfItsClip")
  public void aCastPowerActsAtTheEndOfItsClip(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.SLAM, CrewSkills.DASH);
    final HuskEntity husk = SkillsKit.husk(context, CLOSE_BY);
    final float health = husk.getHealth();
    press(player, CrewSkills.SLAM);
    press(player, CrewSkills.DASH);
    expectShown(context, player, PowerRefusal.BUSY);
    final long start = context.getWorld().getTime();
    context.runAtEveryTick(
        () -> {
          final long gone = context.getWorld().getTime() - start;
          if (gone < CAST_TICKS) {
            context.assertEquals(husk.getHealth(), health, "the husk's health at " + gone);
            expectUnused(context, player, CrewSkills.SLAM, "before the clip is over");
          }
        });
    context.runAtTick(
        SkillsKit.LOAD + CAST_TICKS + 2,
        () -> {
          context.assertTrue(husk.getHealth() < health, "the husk was hit");
          context.assertEquals(player.experienceLevel, LEVELS - 3, "the levels left");
          context.assertTrue(
              PlayerPowers.cooldownTicks(player, CrewSkills.SLAM) > 0, "the power cools down");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.damageStopsACastAndNothingIsUsed")
  public void damageStopsACastAndNothingIsUsed(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.SLAM);
    final HuskEntity husk = SkillsKit.husk(context, CLOSE_BY);
    final float health = husk.getHealth();
    press(player, CrewSkills.SLAM);
    player.damage(player.getDamageSources().generic(), 1.0F);
    expectShown(context, player, PowerRefusal.INTERRUPTED);
    context.assertTrue(
        PlayerClips.playing(player, ClipChannel.ACTION).isEmpty(), "the clip stopped");
    context.runAtTick(
        SkillsKit.LOAD + CAST_TICKS + 2,
        () -> {
          context.assertEquals(husk.getHealth(), health, "the husk's health");
          expectUnused(context, player, CrewSkills.SLAM, "after the cast was stopped");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowersGameTest.aModCanStartAndEndCooldowns")
  public void aModCanStartAndEndCooldowns(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH, CrewSkills.SLAM);
    PlayerPowers.startCooldown(player, CrewSkills.DASH, 30);
    PlayerPowers.startCooldown(player, CrewSkills.SLAM, 40);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 30, "the cooldown the mod started");
    PlayerPowers.startCooldown(player, CrewSkills.DASH, 0);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 0, "the cooldown the mod ended");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.SLAM), 40, "the other cooldown");
    PlayerPowers.clearCooldowns(player);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.SLAM), 0, "the other once all are cleared");
    context.assertEquals(
        PlayerSkills.progress(player, CrewSkills.POOL).learned().size(), 2, "the skills kept");
    TestPlayers.finish(context, player);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowersGameTest.aFreePowerCostsNothing")
  public void aFreePowerCostsNothing(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.DASH);
    CrewPowers.setFreeDashes(player, true);
    context.assertEquals(use(player), Optional.empty(), "the first free use");
    expectUnpaid(context, player, 0);
    PlayerPowers.startCooldown(player, CrewSkills.DASH, 30);
    player.setExperienceLevel(0);
    context.assertEquals(use(player), Optional.empty(), "a free use with no levels, cooling down");
    player.setExperienceLevel(LEVELS);
    expectUnpaid(context, player, 30);
    CrewPowers.tieHands(player, true);
    context.assertEquals(
        use(player), Optional.of(CrewPowers.HANDS_TIED), "a check that is not a cost");
    CrewPowers.tieHands(player, false);
    CrewPowers.setFreeDashes(player, false);
    context.assertEquals(
        use(player), Optional.of(PowerRefusal.COOLING_DOWN), "the cooldown once it is not free");
    TestPlayers.finish(context, player);
  }

  private static Optional<PowerRefusal> use(final ServerPlayerEntity player) {
    return PlayerPowers.use(player, CrewSkills.DASH);
  }

  private static void expectUnpaid(
      final TestContext context, final ServerPlayerEntity player, final int cooldown) {
    context.assertEquals(player.experienceLevel, LEVELS, "the levels after a free use");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), cooldown, "the cooldown after it");
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowersGameTest.aStoppedCastKeepsTheFirstChoice")
  public void aStoppedCastKeepsTheFirstChoice(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.HURL);
    final HuskEntity husk = SkillsKit.husk(context, CLOSE_BY);
    player.setPitch(90.0F);
    press(player, CrewSkills.HURL);
    context.assertEquals(ReceivedPackets.actionBarKeys(player), PROMPT, "the prompt");
    press(player, CrewSkills.HURL);
    player.damage(player.getDamageSources().generic(), 1.0F);
    expectUnused(context, player, CrewSkills.HURL, "after the cast was stopped");
    ReceivedPackets.forget(player);
    press(player, CrewSkills.HURL);
    context.assertEquals(
        ReceivedPackets.actionBarKeys(player),
        List.of(),
        "the choice does not have to be made again");
    context.runAtTick(
        SkillsKit.LOAD + CAST_TICKS + 2,
        () -> {
          context.assertTrue(husk.squaredDistanceTo(player) < 0.01, "the husk was sent there");
          context.assertEquals(player.experienceLevel, LEVELS - 1, "the levels left");
          TestPlayers.finish(context, player);
        });
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowersGameTest.eachEffectKeepsItsOwnChoice")
  public void eachEffectKeepsItsOwnChoice(final TestContext context) {
    final ServerPlayerEntity player = crew(context, CrewSkills.LOCKPICK);
    press(player, CrewSkills.LOCKPICK);
    press(player, CrewSkills.LOCKPICK);
    player.setSneaking(true);
    press(player, CrewSkills.LOCKPICK);
    expectToldLast(context, player, "looked at pick 1", "looked at pick 2");
    expectUnused(context, player, CrewSkills.LOCKPICK, "while an effect still had to choose");
    player.setSneaking(false);
    press(player, CrewSkills.LOCKPICK);
    expectToldLast(context, player, "picked 1", "picked 2", "used " + CrewSkills.LOCKPICK);
    context.assertEquals(player.experienceLevel, LEVELS - 1, "the levels left");
    TestPlayers.finish(context, player);
  }

  private static void expectToldLast(
      final TestContext context, final ServerPlayerEntity player, final String... last) {
    final List<String> told = CrewSkills.told(player);
    context.assertEquals(
        told.subList(Math.max(0, told.size() - last.length), told.size()),
        List.of(last),
        "the last things told");
  }
}
