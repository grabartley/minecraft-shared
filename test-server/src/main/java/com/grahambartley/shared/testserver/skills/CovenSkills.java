package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.LearnRefusal;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillConditions;
import com.grahambartley.shared.skills.api.SkillMigration;
import com.grahambartley.shared.skills.api.SkillPool;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.minecraft.entity.player.PlayerEntity;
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
          .register();
  public static final SkillPool DAY =
      SkillPool.builder(id("day"), new PointCurve(100, 5.0)).revision(1).register();

  private static final String IS_NIGHT = "gb_test_coven_night";

  @Override
  public void onInitialize() {
    SkillConditions.register(id("is_night"), CovenSkills::isNight);
    SkillConditions.register(id("is_day"), player -> !isNight(player));
    SkillMigration.adopt(
        NightbornSave.ID,
        NightbornSave.CODEC,
        old -> Map.of(NIGHT, old.vampire().toProgress(), DAY, old.hunter().toProgress()));
  }

  static void setNight(final PlayerEntity player, final boolean night) {
    if (night) {
      player.addCommandTag(IS_NIGHT);
    } else {
      player.removeCommandTag(IS_NIGHT);
    }
  }

  private static boolean isNight(final PlayerEntity player) {
    return player.getCommandTags().contains(IS_NIGHT);
  }

  static Identifier id(final String path) {
    return Identifier.of(NAMESPACE, path);
  }
}
