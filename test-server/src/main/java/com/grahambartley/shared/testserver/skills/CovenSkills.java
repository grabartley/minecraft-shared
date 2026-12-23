package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.OldSkills;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillCommands;
import com.grahambartley.shared.skills.api.SkillConditions;
import com.grahambartley.shared.skills.api.SkillMigration;
import com.grahambartley.shared.skills.api.SkillPool;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.Identifier;

public final class CovenSkills implements ModInitializer {

  public static final String NAMESPACE = "gb_test_coven";
  public static final Identifier CLAWS = id("night/claws");
  public static final Identifier LONG_CLAWS = id("night/long_claws");
  public static final Identifier STAKES = id("day/stakes");
  public static final LearnRefusal NEEDS_STAGE = new LearnRefusal(id("needs_stage"));
  public static final DataKey<Integer> STAGE = DataKey.of(id("stage"), Codec.INT);

  public static final SkillPool NIGHT =
      SkillPool.builder(id("night"), new PointCurve(100, 5.0))
          .check(
              attempt ->
                  attempt.skill().extra().get(STAGE).orElse(0) > attempt.player().experienceLevel
                      ? Optional.of(NEEDS_STAGE)
                      : Optional.empty())
          .barOrder(0, 1, 2, 3, 4)
          .register();
  public static final SkillPool DAY =
      SkillPool.builder(id("day"), new PointCurve(100, 5.0)).revision(1).register();

  static final OldSkills<NightbornSave> OLD_SKILLS =
      SkillMigration.adopt(
          NightbornSave.ID,
          NightbornSave.CODEC,
          old -> Map.of(NIGHT, old.vampire().toProgress(), DAY, old.hunter().toProgress()));

  static final Identifier OLD_COOLDOWNS = Identifier.of("nightborn", "power_cooldowns");

  private static final AttachmentType<Boolean> IS_NIGHT = SkillsKit.syncedSwitch(id("night"));

  @Override
  public void onInitialize() {
    CovenPowers.register();
    SkillMigration.adoptCooldowns(
        OLD_COOLDOWNS, Codec.unboundedMap(Identifier.CODEC, Codec.LONG), Function.identity());
    SkillConditions.register(id("is_night"), CovenSkills::isNight);
    SkillConditions.register(id("is_day"), player -> !isNight(player));
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, access, environment) ->
            dispatcher.register(
                CommandManager.literal(NAMESPACE)
                    .then(SkillsKit.toggle("night", player -> setNight(player, true)))
                    .then(SkillsKit.toggle("day", player -> setNight(player, false)))
                    .then(SkillCommands.add(CommandManager.literal("skills"), NIGHT))));
  }

  static void setNight(final PlayerEntity player, final boolean night) {
    player.setAttached(IS_NIGHT, night);
  }

  private static boolean isNight(final PlayerEntity player) {
    return player.getAttachedOrElse(IS_NIGHT, false);
  }

  static Identifier id(final String path) {
    return Identifier.of(NAMESPACE, path);
  }
}
