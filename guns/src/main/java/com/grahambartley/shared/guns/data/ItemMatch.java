package com.grahambartley.shared.guns.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public record ItemMatch(Identifier id, boolean tag) {

  static final String TAG_MARK = "#";

  public static final Codec<ItemMatch> CODEC =
      Codec.STRING.comapFlatMap(ItemMatch::parse, ItemMatch::asString);

  public static ItemMatch item(final Identifier id) {
    return new ItemMatch(id, false);
  }

  public static ItemMatch tag(final TagKey<Item> tag) {
    return new ItemMatch(tag.id(), true);
  }

  public static DataResult<ItemMatch> parse(final String text) {
    final boolean tag = text.startsWith(TAG_MARK);
    return Identifier.validate(tag ? text.substring(1) : text).map(id -> new ItemMatch(id, tag));
  }

  public String asString() {
    return tag ? TAG_MARK + id : id.toString();
  }

  public boolean matches(final ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }
    return tag
        ? stack.isIn(TagKey.of(RegistryKeys.ITEM, id))
        : Registries.ITEM.getId(stack.getItem()).equals(id);
  }

  public Stream<Item> items() {
    if (!tag) {
      return Registries.ITEM.getOrEmpty(id).stream();
    }
    return StreamSupport.stream(
            Registries.ITEM.iterateEntries(TagKey.of(RegistryKeys.ITEM, id)).spliterator(), false)
        .map(RegistryEntry::value);
  }

  public Optional<Item> first() {
    return items().findFirst();
  }
}
