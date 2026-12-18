package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.body.Bodies;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

public final class LimbPenalties {

  public static final Identifier SLOWER = Gore.id("lost_limb_speed");
  public static final Identifier LOWER = Gore.id("lost_limb_jump");
  public static final Identifier CLUMSIER = Gore.id("lost_limb_attack_speed");
  public static final Identifier NEARER = Gore.id("lost_limb_reach");
  public static final Identifier CLAMBER = Gore.id("lost_limb_step");

  private LimbPenalties() {}

  public static LimbCost cost(final LivingEntity entity) {
    return LimbCostData.costs(entity.getWorld().getRegistryManager())
        .total(LimbLosses.of(Bodies.state(entity), Handedness.natural(entity), aloft(entity)));
  }

  public static boolean aloft(final LivingEntity entity) {
    return entity.isFallFlying() || GoreEvents.ALOFT.invoker().test(entity);
  }

  public static Box attackBox(final MobEntity mob, final Box attack) {
    if (!mob.hasAttached(Bodies.TYPE)) {
      return attack;
    }
    final double loss = cost(mob).reachLoss((attack.getLengthX() - mob.getWidth()) / 2.0);
    return loss > 0.0 ? attack.contract(loss, 0.0, loss) : attack;
  }

  public static void apply(final LivingEntity entity) {
    final LimbCost cost = cost(entity);
    set(
        entity,
        EntityAttributes.GENERIC_MOVEMENT_SPEED,
        SLOWER,
        cost.movementSpeed(),
        Operation.ADD_MULTIPLIED_TOTAL);
    set(
        entity,
        EntityAttributes.GENERIC_JUMP_STRENGTH,
        LOWER,
        cost.jumpStrength(),
        Operation.ADD_MULTIPLIED_TOTAL);
    set(
        entity,
        EntityAttributes.GENERIC_ATTACK_SPEED,
        CLUMSIER,
        cost.attackSpeed(),
        Operation.ADD_MULTIPLIED_TOTAL);
    set(
        entity,
        EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE,
        NEARER,
        cost.reach(),
        Operation.ADD_MULTIPLIED_TOTAL);
    set(
        entity,
        EntityAttributes.GENERIC_STEP_HEIGHT,
        CLAMBER,
        cost.stepHeight(),
        Operation.ADD_VALUE);
    if (!cost.sprint() && entity.isSprinting()) {
      entity.setSprinting(false);
    }
  }

  public static boolean sprintBarred(final LivingEntity entity) {
    return entity.hasAttached(Bodies.TYPE) && !cost(entity).sprint();
  }

  public static int meleeCooldown(final LivingEntity entity, final int baseTicks) {
    return entity.hasAttached(Bodies.TYPE) ? cost(entity).cooldown(baseTicks) : baseTicks;
  }

  private static void set(
      final LivingEntity entity,
      final RegistryEntry<EntityAttribute> attribute,
      final Identifier id,
      final double value,
      final Operation operation) {
    final EntityAttributeInstance instance = entity.getAttributeInstance(attribute);
    if (instance == null) {
      return;
    }
    if (value == 0.0) {
      instance.removeModifier(id);
      return;
    }
    final EntityAttributeModifier current = instance.getModifier(id);
    if (current != null && current.value() == value && current.operation() == operation) {
      return;
    }
    instance.overwritePersistentModifier(new EntityAttributeModifier(id, value, operation));
  }
}
