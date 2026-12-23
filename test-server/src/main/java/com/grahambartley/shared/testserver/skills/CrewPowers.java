package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.DataKey;
import com.grahambartley.shared.skills.api.PlayerPowers;
import com.grahambartley.shared.skills.api.PowerAim;
import com.grahambartley.shared.skills.api.PowerCheck;
import com.grahambartley.shared.skills.api.PowerCost;
import com.grahambartley.shared.skills.api.PowerEffect;
import com.grahambartley.shared.skills.api.PowerEffectType;
import com.grahambartley.shared.skills.api.PowerEnd;
import com.grahambartley.shared.skills.api.PowerHeading;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.skills.api.PowerUse;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

public final class CrewPowers {

  public static final PowerRefusal NOBODY = new PowerRefusal(CrewSkills.id("nobody"));
  public static final PowerRefusal NO_PLACE = new PowerRefusal(CrewSkills.id("no_place"));
  public static final PowerRefusal HANDS_TIED = new PowerRefusal(CrewSkills.id("hands_tied"));
  public static final PowerRefusal TOO_FEW_LEVELS =
      new PowerRefusal(CrewSkills.id("too_few_levels"));
  public static final DataKey<Integer> LEVELS = DataKey.of(CrewSkills.id("levels"), Codec.INT);

  private static final AttachmentType<Boolean> TIED =
      SkillsKit.syncedSwitch(CrewSkills.id("hands_tied"));
  private static final AttachmentType<Boolean> FREE_DASHES =
      SkillsKit.syncedSwitch(CrewSkills.id("free_dashes"));

  static final PowerCheck HANDS_FREE =
      (player, use) ->
          player.getAttachedOrElse(TIED, false) ? Optional.of(HANDS_TIED) : Optional.empty();

  static final PowerCost LEVEL_COST =
      new PowerCost() {
        @Override
        public Optional<PowerRefusal> check(final ServerPlayerEntity player, final PowerUse use) {
          return player.experienceLevel < levels(use)
              ? Optional.of(TOO_FEW_LEVELS)
              : Optional.empty();
        }

        @Override
        public void take(final ServerPlayerEntity player, final PowerUse use) {
          player.addExperienceLevels(-levels(use));
        }
      };

  private static final PowerEffectType<Dash> DASH =
      PowerEffectType.register(
          CrewSkills.id("dash"), Codec.DOUBLE.fieldOf("strength").xmap(Dash::new, Dash::strength));
  private static final PowerEffectType<Shroud> SHROUD =
      PowerEffectType.register(CrewSkills.id("shroud"), MapCodec.unit(new Shroud()));
  private static final PowerEffectType<Send> SEND =
      PowerEffectType.register(
          CrewSkills.id("send"), Codec.DOUBLE.fieldOf("reach").xmap(Send::new, Send::reach));
  private static final PowerEffectType<Slam> SLAM =
      PowerEffectType.register(
          CrewSkills.id("slam"), Codec.FLOAT.fieldOf("damage").xmap(Slam::new, Slam::damage));

  private static final PowerEffectType<Pick> PICK =
      PowerEffectType.register(
          CrewSkills.id("pick"), Codec.INT.fieldOf("picks").xmap(Pick::new, Pick::picks));

  private static final double SLAM_REACH = 4.0;

  private CrewPowers() {}

  static void register() {}

  static void tieHands(final PlayerEntity player, final boolean tied) {
    player.setAttached(TIED, tied);
  }

  static void setFreeDashes(final PlayerEntity player, final boolean free) {
    player.setAttached(FREE_DASHES, free);
  }

  static boolean isFree(final PlayerEntity player, final Identifier skill) {
    return skill.equals(CrewSkills.DASH) && player.getAttachedOrElse(FREE_DASHES, false);
  }

  private static int levels(final PowerUse use) {
    return use.power().extra().get(LEVELS).orElse(0);
  }

  private static List<LivingEntity> near(final LivingEntity user, final double reach) {
    return user
        .getWorld()
        .getEntitiesByClass(
            LivingEntity.class,
            user.getBoundingBox().expand(reach),
            other -> other != user && other.isAlive())
        .stream()
        .sorted(Comparator.comparingDouble(user::squaredDistanceTo))
        .toList();
  }

  record Dash(double strength) implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return DASH;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      return PowerAim.ready(
          () -> {
            final LivingEntity user = use.user();
            final Vec3d way =
                Vec3d.fromPolar(0.0F, user.getYaw() + turn(use.heading())).multiply(strength);
            user.addVelocity(way.x, strength / 4.0, way.z);
            user.velocityModified = true;
          });
    }

    private static float turn(final PowerHeading heading) {
      return switch (heading) {
        case NONE, FORWARD -> 0.0F;
        case BACK -> 180.0F;
        case LEFT -> -90.0F;
        case RIGHT -> 90.0F;
      };
    }
  }

  record Shroud() implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return SHROUD;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      return PowerAim.ready(() -> use.user().setInvisible(true));
    }

    @Override
    public Optional<PowerAim> again(final PowerUse use) {
      return use.user() instanceof final ServerPlayerEntity player
              && PlayerPowers.isLasting(player, use.skillId())
          ? Optional.of(PowerAim.ready(() -> PlayerPowers.end(player, use.skillId())))
          : Optional.empty();
    }

    @Override
    public void carriedOver(final LivingEntity user) {
      user.setInvisible(true);
    }

    @Override
    public void ended(final LivingEntity user, final PowerEnd why) {
      user.setInvisible(false);
      CrewSkills.tell(user, "shroud ended: " + why);
    }
  }

  record Send(double reach) implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return SEND;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      return use.choice(LivingEntity.class)
          .map(chosen -> to(use.user(), chosen))
          .orElseGet(
              () ->
                  near(use.user(), reach).stream()
                      .findFirst()
                      .map(Send::choose)
                      .orElseGet(() -> PowerAim.refused(NOBODY)));
    }

    private static PowerAim choose(final LivingEntity chosen) {
      return PowerAim.choose(
          chosen, Text.translatable("gb_test_crew.send.where", chosen.getDisplayName()));
    }

    private PowerAim to(final LivingEntity user, final LivingEntity chosen) {
      final HitResult place = user.raycast(reach, 1.0F, false);
      return chosen.isAlive() && place.getType() == HitResult.Type.BLOCK
          ? PowerAim.ready(
              () -> chosen.requestTeleport(place.getPos().x, place.getPos().y, place.getPos().z))
          : PowerAim.refused(NO_PLACE);
    }
  }

  record Slam(float damage) implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return SLAM;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      final List<LivingEntity> hit = near(use.user(), SLAM_REACH);
      return hit.isEmpty()
          ? PowerAim.refused(NOBODY)
          : PowerAim.ready(
              () ->
                  hit.forEach(
                      other ->
                          other.damage(
                              use.user().getDamageSources().mobAttack(use.user()), damage)));
    }
  }

  record Pick(int picks) implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return PICK;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      final int made = use.choice(Integer.class).orElse(0);
      return made < picks
          ? PowerAim.choose(made + 1, Text.translatable("gb_test_crew.pick.again"))
          : PowerAim.ready(() -> CrewSkills.tell(use.user(), "picked " + made));
    }

    @Override
    public Optional<PowerAim> again(final PowerUse use) {
      return use.choice(Integer.class)
          .filter(made -> use.user().isSneaking())
          .map(made -> PowerAim.ready(() -> CrewSkills.tell(use.user(), "looked at pick " + made)));
    }
  }
}
