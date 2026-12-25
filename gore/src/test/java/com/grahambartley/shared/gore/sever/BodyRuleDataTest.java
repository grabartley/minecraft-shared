package com.grahambartley.shared.gore.sever;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.api.BodyRule;
import com.grahambartley.shared.gore.api.Cutting;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import com.mojang.serialization.Lifecycle;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.SimpleRegistry;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class BodyRuleDataTest {

  @ParameterizedTest(name = "{0}")
  @CsvSource({"zombie", "player", "villager"})
  @DisplayName("a mob with no body rule loaded keeps its body and cuts only with blades")
  void fallsBack(final String id) {
    assertEquals(
        BodyRule.DEFAULT,
        BodyRuleData.rule(
            DynamicRegistryManager.EMPTY, EntityType.get("minecraft:" + id).orElseThrow()));
  }

  @ParameterizedTest(name = "{0}: maimable {1}")
  @CsvSource({"zombie, true", "skeleton, false", "player, false"})
  @DisplayName("a loaded body rule is found by the entity type's id")
  void findsByEntityType(final String id, final boolean maimable) {
    final SimpleRegistry<BodyRule> registry =
        new SimpleRegistry<>(BodyRuleData.RULES, Lifecycle.stable());
    Registry.register(
        registry,
        Identifier.ofVanilla("zombie"),
        new BodyRule(true, true, 0.5F, Cutting.ALL, false, false));
    registry.freeze();
    assertEquals(
        maimable,
        BodyRuleData.rule(
                new DynamicRegistryManager.ImmutableImpl(List.of(registry)),
                EntityType.get("minecraft:" + id).orElseThrow())
            .maimable());
  }

  @ParameterizedTest(name = "rules [{0}], known [{1}]: unknown [{2}]")
  @CsvSource(
      delimiter = '|',
      value = {
        "example:walker example:giant | example:walker example:giant | ''",
        "example:walkr example:giant | example:walker example:giant | example:walkr",
        "example:b example:a | '' | example:a example:b",
        "'' | example:walker | ''"
      })
  @DisplayName("a body rule that names no entity type is reported")
  void unknown(final String rules, final String known, final String expected) {
    final Set<Identifier> types = Set.copyOf(ids(known));
    assertEquals(ids(expected), BodyRuleData.unknown(ids(rules), types::contains));
  }

  private static List<Identifier> ids(final String list) {
    return list.isBlank() ? List.of() : Arrays.stream(list.split(" ")).map(Identifier::of).toList();
  }
}
