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
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.Identifier;

public final class CrewSkills implements ModInitializer {

  public static final String NAMESPACE = "gb_test_crew";
  public static final Identifier SOFT_STEP = id("shadow/soft_step");
  public static final Identifier STILL_AIR = id("shadow/still_air");
  public static final Identifier SILVER_TONGUE = id("charm/silver_tongue");
  public static final Identifier THICK_SKIN = id("force/thick_skin");
  public static final Identifier DASH = id("gadgets/dash");
  public static final Identifier SHROUD = id("gadgets/shroud");
  public static final Identifier SEND = id("gadgets/send");
  public static final Identifier SLAM = id("gadgets/slam");
  public static final Identifier HURL = id("gadgets/hurl");
  public static final Identifier LOCKPICK = id("gadgets/lockpick");
  public static final Identifier QUIET_STEPS = id("quiet_steps");
  public static final Identifier QUICK_HANDS = id("quick_hands");
  public static final Identifier SHROUD_CUE = id("shroud");
  public static final Identifier THUD_CUE = id("thud");
  public static final int POINTS_TO_FILL = 13;

  public static final SkillPool POOL =
      SkillPool.builder(id("crew"), new PointCurve(200, 1.0))
          .capped()
          .enabledWhen(CrewSkills::isOn)
          .powerCheck(CrewPowers.HANDS_FREE)
          .powerCost(CrewPowers.LEVEL_COST)
          .cooldownCut(QUICK_HANDS)
          .freeWhen(CrewPowers::isFree)
          .register();

  private static final AttachmentType<Boolean> SWITCHED_OFF = SkillsKit.syncedSwitch(id("off"));
  private static final Map<UUID, List<String>> TOLD = new ConcurrentHashMap<>();

  @Override
  public void onInitialize() {
    CrewPowers.register();
    SkillEvents.POWER_USED.register((player, use) -> tell(player, "used " + use.skillId()));
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, access, environment) ->
            dispatcher.register(
                CommandManager.literal(NAMESPACE)
                    .then(SkillsKit.toggle("on", player -> setOn(player, true)))
                    .then(SkillsKit.toggle("off", player -> setOn(player, false)))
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
    player.setAttached(SWITCHED_OFF, !on);
  }

  static List<String> told(final PlayerEntity player) {
    return TOLD.getOrDefault(player.getUuid(), List.of());
  }

  private static boolean isOn(final PlayerEntity player) {
    return !player.getAttachedOrElse(SWITCHED_OFF, false);
  }

  static void tell(final LivingEntity who, final String what) {
    TOLD.computeIfAbsent(who.getUuid(), id -> new ArrayList<>()).add(what);
  }

  static Identifier id(final String path) {
    return Identifier.of(NAMESPACE, path);
  }
}
