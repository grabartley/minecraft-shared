package com.grahambartley.shared.predicates.api;

import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

public final class EntityPredicates {

  private EntityPredicates() {}

  public static boolean matches(final Entity entity, final Identifier predicate) {
    if (!(entity.getWorld() instanceof ServerWorld world)) {
      throw new IllegalArgumentException("Predicates are only loaded on the server: " + predicate);
    }
    return world
        .getServer()
        .getReloadableRegistries()
        .getRegistryManager()
        .get(RegistryKeys.PREDICATE)
        .getOrEmpty(RegistryKey.of(RegistryKeys.PREDICATE, predicate))
        .filter(condition -> holds(condition, contextOf(entity, world)))
        .isPresent();
  }

  private static boolean holds(final LootCondition condition, final LootContext context) {
    context.markActive(LootContext.predicate(condition));
    return condition.test(context);
  }

  private static LootContext contextOf(final Entity entity, final ServerWorld world) {
    return new LootContext.Builder(
            new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, entity.getPos())
                .add(LootContextParameters.THIS_ENTITY, entity)
                .build(LootContextTypes.COMMAND))
        .build(Optional.empty());
  }
}
