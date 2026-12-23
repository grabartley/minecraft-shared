package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class GunTagsTest {

  static Stream<Arguments> tags() {
    return Stream.of(
        Arguments.of(GunTags.AMMUNITION, "ammunition"),
        Arguments.of(GunTags.SILVER_AMMUNITION, "ammunition/silver"),
        Arguments.of(GunTags.AMMO_CARRIERS, "ammo_carriers"),
        Arguments.of(GunTags.GUN_CLEANING_TOOLS, "tools/gun_cleaning"),
        Arguments.of(GunTags.GUNS, "tools/guns"));
  }

  @ParameterizedTest
  @MethodSource("tags")
  @DisplayName("every tag is a shared item tag in the c namespace")
  void common(final TagKey<Item> tag, final String path) {
    assertEquals(RegistryKeys.ITEM, tag.registry());
    assertEquals(Identifier.of("c", path), tag.id());
  }

  @ParameterizedTest
  @EnumSource(ImpactKind.class)
  @DisplayName("each kind of impact has its own block tag under the module's name")
  void impact(final ImpactKind kind) {
    assertEquals(RegistryKeys.BLOCK, GunTags.impact(kind).registry());
    assertEquals(Identifier.of("gb_guns", "impact/" + kind.asString()), GunTags.impact(kind).id());
  }
}
