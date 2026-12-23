package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.gametest.TestPlayers;
import com.grahambartley.shared.skills.SkillsModule;
import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PlayerSkills;
import com.grahambartley.shared.skills.api.PoolProgress;
import com.grahambartley.shared.skills.api.PowerBar;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

public final class SkillsMigrationGameTest implements FabricGameTest {

  private static final String NIGHTBORN_PLAYER = "/data/gb_test_coven/nightborn_player.snbt";

  private static NbtCompound nightbornPlayer() {
    try (InputStream file = SkillsMigrationGameTest.class.getResourceAsStream(NIGHTBORN_PLAYER)) {
      return parse(new String(file.readAllBytes(), StandardCharsets.UTF_8));
    } catch (final IOException error) {
      throw new UncheckedIOException(error);
    }
  }

  private static NbtCompound parse(final String text) {
    try {
      return StringNbtReader.parse(text.strip());
    } catch (final CommandSyntaxException error) {
      throw new IllegalStateException(error);
    }
  }

  private static Identifier nightborn(final String path) {
    return Identifier.of("nightborn", path);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.aNightbornPlayerKeepsEverything")
  public void aNightbornPlayerKeepsEverything(final TestContext context) {
    final ServerPlayerEntity player =
        SkillsKit.joinWithSave(context, NightbornSave.ID, nightbornPlayer());
    final PoolProgress vampire = PlayerSkills.progress(player, CovenSkills.NIGHT);
    context.assertEquals(vampire.earned(), 12, "the vampire points earned");
    context.assertEquals(vampire.given(), 0, "the vampire points given");
    context.assertEquals(vampire.free(), 7, "the vampire points left");
    context.assertEquals(vampire.experience(), 37.5, "the vampire experience");
    context.assertEquals(
        vampire.learned(),
        List.of(
            new LearnedSkill(nightborn("beast/claws"), 1),
            new LearnedSkill(nightborn("beast/claws"), 2),
            new LearnedSkill(nightborn("shadow/shadow_step"), 2)),
        "the vampire skills");
    context.assertEquals(
        vampire.notes().get(NightbornSave.BLOODLINES).orElseThrow(),
        List.of(nightborn("beast"), nightborn("shadow")),
        "the bloodlines");
    context.assertEquals(
        vampire.bar().orElseThrow(),
        PowerBar.EMPTY.with(0, nightborn("shadow/shadow_step")).with(2, nightborn("beast/claws")),
        "the power bar");
    final PoolProgress hunter = PlayerSkills.progress(player, CovenSkills.DAY);
    context.assertEquals(hunter.earned(), 4, "the hunter points earned");
    context.assertEquals(hunter.experience(), 8.25, "the hunter experience");
    context.assertEquals(
        hunter.learned(),
        List.of(new LearnedSkill(nightborn("hunter/stakewright"), 2)),
        "the hunter skills");
    context.assertTrue(hunter.bar().isEmpty(), "a hunter who never set a bar has none");
    context.assertTrue(
        SkillsKit.savedAttachment(player, NightbornSave.ID) == null, "the old copy is gone");
    context.assertTrue(
        SkillsKit.savedAttachment(player, SkillsModule.id("progress")) != null,
        "the new copy is saved");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.aNightbornPlayerKeepsTheirCooldowns")
  public void aNightbornPlayerKeepsTheirCooldowns(final TestContext context) {
    final long now = context.getWorld().getTime();
    final NbtCompound cooldowns = new NbtCompound();
    cooldowns.putLong("nightborn:beast/claws", now + 1_000);
    cooldowns.putLong("nightborn:shadow/shadow_step", now);
    final ServerPlayerEntity player =
        SkillsKit.joinWithSaves(
            context,
            Map.of(NightbornSave.ID, nightbornPlayer(), CovenSkills.OLD_COOLDOWNS, cooldowns));
    context.assertEquals(
        now + 1_000 - context.getWorld().getTime(),
        (long) PlayerPowers.cooldownTicks(player, nightborn("beast/claws")),
        "the ticks left");
    context.assertEquals(
        PlayerPowers.cooldownTicks(player, nightborn("shadow/shadow_step")), 0, "one that is over");
    context.assertEquals(
        PlayerSkills.progress(player, CovenSkills.NIGHT).earned(), 12, "the vampire points");
    context.assertTrue(
        SkillsKit.savedAttachment(player, CovenSkills.OLD_COOLDOWNS) == null,
        "the old copy is gone");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.anOldRevisionGivesEveryPointBack")
  public void anOldRevisionGivesEveryPointBack(final TestContext context) {
    final NbtCompound old = nightbornPlayer();
    old.getCompound("hunter").remove("revision");
    final ServerPlayerEntity player = SkillsKit.joinWithSave(context, NightbornSave.ID, old);
    final PoolProgress hunter = PlayerSkills.progress(player, CovenSkills.DAY);
    context.assertEquals(hunter.learned(), List.of(), "the hunter skills");
    context.assertEquals(hunter.free(), 4, "the hunter points left");
    context.assertEquals(hunter.revision(), 1, "the hunter revision");
    context.assertEquals(
        PlayerSkills.progress(player, CovenSkills.NIGHT).learned().size(), 3, "the vampire skills");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.anOldSaveThatCannotBeReadIsKept")
  public void anOldSaveThatCannotBeReadIsKept(final TestContext context) {
    final NbtCompound broken = nightbornPlayer();
    broken.putString("vampire", "gone wrong");
    final ServerPlayerEntity player = SkillsKit.joinWithSave(context, NightbornSave.ID, broken);
    context.assertEquals(
        PlayerSkills.progress(player, CovenSkills.NIGHT), PoolProgress.EMPTY, "the progress");
    context.assertEquals(
        SkillsKit.savedAttachment(player, NightbornSave.ID), broken, "the old copy");
    TestPlayers.finish(context, player);
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.aModCanTakeAMobsOldSkillsOnce")
  public void aModCanTakeAMobsOldSkillsOnce(final TestContext context) {
    final HuskEntity mob = huskWithSave(context, nightbornPlayer());
    final NightbornSave old = CovenSkills.OLD_SKILLS.take(mob).orElseThrow();
    context.assertEquals(old.vampire().earned(), 12, "the vampire points earned");
    context.assertEquals(old.vampire().bought().size(), 3, "the vampire skills");
    context.assertTrue(
        SkillsKit.savedAttachment(mob, NightbornSave.ID) == null, "the old copy is gone");
    context.assertTrue(CovenSkills.OLD_SKILLS.take(mob).isEmpty(), "nothing is left to take");
    context.complete();
  }

  @GameTest(
      templateName = SkillsKit.ARENA,
      batchId = "SkillsMigrationGameTest.aMobsOldSkillsThatCannotBeReadAreKept")
  public void aMobsOldSkillsThatCannotBeReadAreKept(final TestContext context) {
    final NbtCompound broken = nightbornPlayer();
    broken.putString("vampire", "gone wrong");
    final HuskEntity mob = huskWithSave(context, broken);
    context.assertTrue(CovenSkills.OLD_SKILLS.take(mob).isEmpty(), "nothing can be read");
    context.assertEquals(SkillsKit.savedAttachment(mob, NightbornSave.ID), broken, "the old copy");
    context.complete();
  }

  private static HuskEntity huskWithSave(final TestContext context, final NbtCompound saved) {
    final HuskEntity mob = context.spawnEntity(EntityType.HUSK, SkillsKit.STAND);
    mob.setAiDisabled(true);
    mob.readNbt(SkillsKit.withAttachment(mob.writeNbt(new NbtCompound()), NightbornSave.ID, saved));
    return mob;
  }
}
