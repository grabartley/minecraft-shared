package com.grahambartley.shared.predicates.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class EntityPredicatesTest {

  private static final Identifier DOWNED = Identifier.of("a_mod", "downed");
  private static final Vec3d STANDING = new Vec3d(8.5, 64.0, -3.5);

  private final Entity entity = mock(Entity.class);
  private final Registry<LootCondition> predicates = mock();

  @BeforeEach
  void onAServer() {
    final ServerWorld world = mock(ServerWorld.class, RETURNS_DEEP_STUBS);
    when(world
            .getServer()
            .getReloadableRegistries()
            .getRegistryManager()
            .get(RegistryKeys.PREDICATE))
        .thenReturn(predicates);
    when(entity.getWorld()).thenReturn(world);
    when(entity.getPos()).thenReturn(STANDING);
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void anEntityMatchesWhenThePredicateSaysSo(final boolean says) {
    load(Optional.of(saying(says)));
    assertEquals(says, EntityPredicates.matches(entity, DOWNED));
  }

  @Test
  void thePredicateIsGivenTheEntityAndWhereItStands() {
    final LootCondition predicate = mock(LootCondition.class);
    when(predicate.test(any(LootContext.class)))
        .thenAnswer(
            call -> {
              final LootContext context = call.getArgument(0);
              return context.get(LootContextParameters.THIS_ENTITY) == entity
                  && STANDING.equals(context.get(LootContextParameters.ORIGIN));
            });
    load(Optional.of(predicate));
    assertTrue(EntityPredicates.matches(entity, DOWNED));
  }

  @Test
  void aPredicateThatRefersToItselfFindsItselfAlreadyBeingTested() {
    final LootCondition predicate = mock(LootCondition.class);
    when(predicate.test(any(LootContext.class)))
        .thenAnswer(
            call ->
                call.getArgument(0, LootContext.class).isActive(LootContext.predicate(predicate)));
    load(Optional.of(predicate));
    assertTrue(EntityPredicates.matches(entity, DOWNED));
  }

  @Test
  void nothingMatchesAPredicateNoDataPackHas() {
    load(Optional.empty());
    assertFalse(EntityPredicates.matches(entity, DOWNED));
  }

  @Test
  void anEntityOnTheClientIsRefused() {
    when(entity.getWorld()).thenReturn(mock(World.class));
    assertThrows(IllegalArgumentException.class, () -> EntityPredicates.matches(entity, DOWNED));
  }

  private static LootCondition saying(final boolean says) {
    final LootCondition predicate = mock(LootCondition.class);
    when(predicate.test(any(LootContext.class))).thenReturn(says);
    return predicate;
  }

  private void load(final Optional<LootCondition> predicate) {
    when(predicates.getOrEmpty(RegistryKey.of(RegistryKeys.PREDICATE, DOWNED)))
        .thenReturn(predicate);
  }
}
