package com.grahambartley.shared.testserver.skills;

import com.grahambartley.shared.skills.api.PowerAim;
import com.grahambartley.shared.skills.api.PowerEffect;
import com.grahambartley.shared.skills.api.PowerEffectType;
import com.grahambartley.shared.skills.api.PowerRefusal;
import com.grahambartley.shared.skills.api.PowerUse;
import com.mojang.serialization.Codec;
import net.minecraft.entity.LivingEntity;

public final class CovenPowers {

  public static final PowerRefusal NOT_HURT = new PowerRefusal(CovenSkills.id("not_hurt"));

  private static final PowerEffectType<Mend> MEND =
      PowerEffectType.register(
          CovenSkills.id("mend"), Codec.FLOAT.fieldOf("health").xmap(Mend::new, Mend::health));

  private CovenPowers() {}

  static void register() {}

  record Mend(float health) implements PowerEffect {

    @Override
    public PowerEffectType<?> type() {
      return MEND;
    }

    @Override
    public PowerAim aim(final PowerUse use) {
      final LivingEntity user = use.user();
      return user.getHealth() < user.getMaxHealth()
          ? PowerAim.ready(() -> user.heal(health))
          : PowerAim.refused(NOT_HURT);
    }
  }
}
