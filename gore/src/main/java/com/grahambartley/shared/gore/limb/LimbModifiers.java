package com.grahambartley.shared.gore.limb;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.Bodies;
import com.grahambartley.shared.gore.api.GoreEvents;
import com.grahambartley.shared.gore.api.Hands;
import com.grahambartley.shared.gore.api.LimbPenalties;
import com.grahambartley.shared.gore.body.BodyAttachment;
import java.util.List;
import java.util.function.ToDoubleFunction;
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

public final class LimbModifiers {

  public static final Identifier SLOWER = Gore.id("lost_limb_speed");
  public static final Identifier LOWER = Gore.id("lost_limb_jump");
  public static final Identifier CLUMSIER = Gore.id("lost_limb_attack_speed");
  public static final Identifier NEARER = Gore.id("lost_limb_reach");
  public static final Identifier CLAMBER = Gore.id("lost_limb_step");

  private record Penalty(
      RegistryEntry<EntityAttribute> attribute,
      Identifier id,
      ToDoubleFunction<LimbCost> value,
      Operation operation) {}

  private static final List<Penalty> PENALTIES =
      List.of(
          new Penalty(
              EntityAttributes.GENERIC_MOVEMENT_SPEED,
              SLOWER,
              LimbCost::movementSpeed,
              Operation.ADD_MULTIPLIED_TOTAL),
          new Penalty(
              EntityAttributes.GENERIC_JUMP_STRENGTH,
              LOWER,
              LimbCost::jumpStrength,
              Operation.ADD_MULTIPLIED_TOTAL),
          new Penalty(
              EntityAttributes.GENERIC_ATTACK_SPEED,
              CLUMSIER,
              LimbCost::attackSpeed,
              Operation.ADD_MULTIPLIED_TOTAL),
          new Penalty(
              EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE,
              NEARER,
              LimbCost::reach,
              Operation.ADD_MULTIPLIED_TOTAL),
          new Penalty(
              EntityAttributes.GENERIC_STEP_HEIGHT,
              CLAMBER,
              LimbCost::stepHeight,
              Operation.ADD_VALUE));

  private LimbModifiers() {}

  public static LimbCost cost(final LivingEntity entity) {
    return LimbCostData.costs(entity.getWorld().getRegistryManager())
        .total(
            LimbLosses.of(
                Bodies.state(entity), Hands.natural(entity), LimbPenalties.aloft(entity)));
  }

  public static Box attackBox(final MobEntity mob, final Box attack) {
    if (!mob.hasAttached(BodyAttachment.TYPE)) {
      return attack;
    }
    final double loss = cost(mob).reachLoss((attack.getLengthX() - mob.getWidth()) / 2.0);
    return loss > 0.0 ? attack.contract(loss, 0.0, loss) : attack;
  }

  public static List<RegistryEntry<EntityAttribute>> attributes() {
    return PENALTIES.stream().map(Penalty::attribute).toList();
  }

  public static void apply(final LivingEntity entity) {
    final LimbCost cost = cost(entity);
    for (final Penalty penalty : PENALTIES) {
      set(
          entity,
          penalty.attribute(),
          penalty.id(),
          penalty.value().applyAsDouble(cost),
          penalty.operation());
    }
    stopBarredSprint(entity);
  }

  public static void stopBarredSprint(final LivingEntity entity) {
    if (entity.isSprinting() && sprintBarred(entity)) {
      entity.setSprinting(false);
    }
  }

  public static boolean sprintBarred(final LivingEntity entity) {
    return GoreEvents.CRAWLS.invoker().test(entity)
        || entity.hasAttached(BodyAttachment.TYPE) && !cost(entity).sprint();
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
