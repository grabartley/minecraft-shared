package com.grahambartley.shared.controls;

import java.util.Optional;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.TagKey;

public interface Situation {

  boolean inWorld();

  Optional<Class<?>> screen();

  boolean holdingTag(TagKey<Item> tag);

  boolean holdingItem(Class<? extends Item> type);

  boolean holdingInMainHand(Class<? extends Item> type);
}
