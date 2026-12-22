package com.grahambartley.shared.controls.impl;

import com.grahambartley.shared.controls.Situation;
import java.util.Optional;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public record FakeSituation(
    boolean inWorld,
    Optional<Class<?>> screen,
    Set<TagKey<Item>> heldTags,
    Set<Class<? extends Item>> heldItems,
    Set<Class<? extends Item>> mainHandItems)
    implements Situation {

  public static final TagKey<Item> GUNS =
      TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/guns"));
  public static final TagKey<Item> SWORDS =
      TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "swords"));

  public static FakeSituation world() {
    return new FakeSituation(true, Optional.empty(), Set.of(), Set.of(), Set.of());
  }

  public static FakeSituation worldHolding(final TagKey<Item> tag) {
    return new FakeSituation(true, Optional.empty(), Set.of(tag), Set.of(), Set.of());
  }

  public static FakeSituation worldHoldingItem(final Class<? extends Item> type) {
    return new FakeSituation(true, Optional.empty(), Set.of(), Set.of(type), Set.of());
  }

  public static FakeSituation worldHoldingInMainHand(final Class<? extends Item> type) {
    return new FakeSituation(true, Optional.empty(), Set.of(), Set.of(type), Set.of(type));
  }

  public static FakeSituation inScreen(final Class<?> type) {
    return new FakeSituation(false, Optional.of(type), Set.of(), Set.of(), Set.of());
  }

  public static FakeSituation inScreenHolding(final Class<?> type, final TagKey<Item> tag) {
    return new FakeSituation(false, Optional.of(type), Set.of(tag), Set.of(), Set.of());
  }

  public static FakeSituation nowhere() {
    return new FakeSituation(false, Optional.empty(), Set.of(), Set.of(), Set.of());
  }

  @Override
  public boolean holdingTag(final TagKey<Item> tag) {
    return heldTags.contains(tag);
  }

  @Override
  public boolean holdingItem(final Class<? extends Item> type) {
    return heldItems.contains(type);
  }

  @Override
  public boolean holdingInMainHand(final Class<? extends Item> type) {
    return mainHandItems.contains(type);
  }
}
