package com.grahambartley.shared.controls;

import java.util.Optional;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public record FakeSituation(boolean inWorld, Optional<Class<?>> screen, Set<TagKey<Item>> held)
    implements Situation {

  public static final TagKey<Item> GUNS =
      TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/guns"));
  public static final TagKey<Item> SWORDS =
      TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "swords"));

  public static FakeSituation world() {
    return new FakeSituation(true, Optional.empty(), Set.of());
  }

  public static FakeSituation worldHolding(final TagKey<Item> tag) {
    return new FakeSituation(true, Optional.empty(), Set.of(tag));
  }

  public static FakeSituation inScreen(final Class<?> type) {
    return new FakeSituation(false, Optional.of(type), Set.of());
  }

  public static FakeSituation inScreenHolding(final Class<?> type, final TagKey<Item> tag) {
    return new FakeSituation(false, Optional.of(type), Set.of(tag));
  }

  public static FakeSituation nowhere() {
    return new FakeSituation(false, Optional.empty(), Set.of());
  }

  @Override
  public boolean holding(final TagKey<Item> tag) {
    return held.contains(tag);
  }
}
