package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.ReceivedPackets;
import com.grahambartley.shared.gametest.TestPlayerSpec;
import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PowerBar;
import com.grahambartley.shared.skills.api.PowerRefusal;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class PowerBarGameTest implements FabricGameTest {

  private static void expectBar(
      final TestContext context,
      final ServerPlayerEntity player,
      final PowerBar bar,
      final String when) {
    context.assertEquals(PlayerPowers.bar(player, CrewSkills.POOL), bar, "the bar " + when);
  }

  @GameTest(templateName = SkillsKit.ARENA, batchId = "PowerBarGameTest.aPlayerArrangesTheirBar")
  public void aPlayerArrangesTheirBar(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    SkillsKit.teach(context, player, CrewSkills.DASH, CrewSkills.SHROUD, CrewSkills.SOFT_STEP);
    expectBar(
        context,
        player,
        PowerBar.EMPTY.with(1, CrewSkills.DASH).with(2, CrewSkills.SHROUD),
        "after learning");
    SkillsKit.place(player, CrewSkills.POOL, 2, CrewSkills.DASH);
    expectBar(
        context,
        player,
        PowerBar.EMPTY.with(1, CrewSkills.SHROUD).with(2, CrewSkills.DASH),
        "after a swap");
    SkillsKit.place(player, CrewSkills.POOL, 1, null);
    final PowerBar cleared = PowerBar.EMPTY.with(2, CrewSkills.DASH);
    expectBar(context, player, cleared, "with a slot cleared");
    ReceivedPackets.forget(player);
    SkillsKit.place(player, CrewSkills.POOL, 0, CrewSkills.SOFT_STEP);
    SkillsKit.place(player, CrewSkills.POOL, 0, CrewSkills.SLAM);
    SkillsKit.place(player, CrewSkills.POOL, PowerBar.SLOTS, CrewSkills.DASH);
    SkillsKit.place(player, CovenSkills.NIGHT, 0, CrewSkills.DASH);
    context.assertEquals(
        ReceivedPackets.actionBarKeys(player),
        List.of(
            PowerRefusal.NO_POWER.translationKey(),
            PowerRefusal.NO_POWER.translationKey(),
            PowerRefusal.UNKNOWN_SLOT.translationKey(),
            PowerRefusal.NO_POWER.translationKey()),
        "the reasons shown");
    expectBar(context, player, cleared, "after changes the server refused");
    TestPlayers.leave(player);
    final ServerPlayerEntity returned =
        TestPlayers.join(context, TestPlayerSpec.at(SkillsKit.STAND).withId(player.getUuid()));
    expectBar(context, returned, cleared, "after rejoining");
    PlayerSkills.forgetAll(returned, CrewSkills.POOL);
    expectBar(context, returned, PowerBar.EMPTY, "with every skill forgotten");
    TestPlayers.finish(context, returned);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "PowerBarGameTest.eachModHasAPageAndTheSameKeysWorkBoth")
  public void eachModHasAPageAndTheSameKeysWorkBoth(final TestContext context) {
    final ServerPlayerEntity player = SkillsKit.join(context);
    context.assertEquals(PlayerPowers.pages(player), List.of(CrewSkills.POOL), "the pages by day");
    CovenSkills.setNight(player, true);
    context.assertEquals(
        PlayerPowers.pages(player),
        List.of(CovenSkills.NIGHT, CrewSkills.POOL),
        "the pages by night");
    SkillsKit.teach(context, player, CrewSkills.DASH, CovenSkills.CLAWS);
    context.assertEquals(
        PlayerPowers.bar(player, CovenSkills.NIGHT),
        PowerBar.EMPTY.with(0, CovenSkills.CLAWS),
        "the bar of a mod that fills from the first slot");
    SkillsKit.place(player, CovenSkills.NIGHT, 1, CovenSkills.CLAWS);
    player.setExperienceLevel(2);
    player.setHealth(10.0F);
    SkillsKit.press(player, CovenSkills.NIGHT, 1);
    context.assertEquals(player.getHealth(), 14.0F, "the health after the coven's power");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 0, "the crew's cooldown");
    SkillsKit.press(player, CrewSkills.POOL, 1);
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, CrewSkills.DASH), 100, "the crew's cooldown once used");
    TestPlayers.finish(context, player);
  }
}
