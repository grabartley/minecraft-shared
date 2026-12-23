package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.LearnedSkill;
import com.grahambartley.shared.skills.api.PointCurve;
import com.grahambartley.shared.skills.api.SkillCommands;
import com.grahambartley.shared.skills.api.SkillEvents;
import com.grahambartley.shared.skills.api.SkillPool;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.Identifier;

public final class CrewSkills implements ModInitializer {

  public static final String NAMESPACE = "gb_test_crew";
  public static final Identifier SOFT_STEP = id("shadow/soft_step");
  public static final Identifier STILL_AIR = id("shadow/still_air");
  public static final Identifier SILVER_TONGUE = id("charm/silver_tongue");
  public static final Identifier THICK_SKIN = id("force/thick_skin");
  public static final Identifier QUIET_STEPS = id("quiet_steps");
  public static final int POINTS_TO_FILL = 7;

  public static final SkillPool POOL =
      SkillPool.builder(id("crew"), new PointCurve(200, 1.0))
          .capped()
          .enabledWhen(CrewSkills::isOn)
          .register();

  private static final String SWITCHED_OFF = "gb_test_crew_off";
  private static final Map<UUID, List<String>> TOLD = new ConcurrentHashMap<>();

  @Override
  public void onInitialize() {
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, access, environment) ->
            dispatcher.register(
                CommandManager.literal(NAMESPACE)
                    .then(SkillCommands.add(CommandManager.literal("skills"), POOL))));
    SkillEvents.EXPERIENCE_GAINED.register(
        (player, pool, amount) -> tell(player, "gained " + amount + " in " + pool));
    SkillEvents.POINTS_EARNED.register(
        (player, pool, points) -> tell(player, "earned " + points + " in " + pool));
    SkillEvents.SKILL_LEARNED.register(
        (player, attempt) ->
            tell(
                player,
                "learned "
                    + attempt.skillId()
                    + " "
                    + attempt.rank()
                    + " in "
                    + attempt.branch().tree()));
    SkillEvents.SKILLS_FORGOTTEN.register(
        (player, pool, ranks) ->
            tell(player, "forgot " + ranks.stream().map(LearnedSkill::skill).toList()));
  }

  static void setOn(final PlayerEntity player, final boolean on) {
    if (on) {
      player.removeCommandTag(SWITCHED_OFF);
    } else {
      player.addCommandTag(SWITCHED_OFF);
    }
  }

  static List<String> told(final PlayerEntity player) {
    return TOLD.getOrDefault(player.getUuid(), List.of());
  }

  private static boolean isOn(final PlayerEntity player) {
    return !player.getCommandTags().contains(SWITCHED_OFF);
  }

  private static void tell(final PlayerEntity player, final String what) {
    TOLD.computeIfAbsent(player.getUuid(), id -> new ArrayList<>()).add(what);
  }

  private static Identifier id(final String path) {
    return Identifier.of(NAMESPACE, path);
  }
}
