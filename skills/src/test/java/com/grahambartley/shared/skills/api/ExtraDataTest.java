package com.grahambartley.shared.skills.api;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExtraDataTest {

  private static final DataKey<Integer> STAGE = DataKey.of(id("stage"), Codec.INT);
  private static final DataKey<List<Integer>> LINES = DataKey.of(id("lines"), Codec.INT.listOf());
  private static final DataKey<List<String>> NAMES = DataKey.of(id("names"), Codec.STRING.listOf());

  @Test
  @DisplayName("A mod reads its own entry with its own codec")
  void read() {
    final ExtraData extra =
        parse(ExtraData.CODEC, "{'test:stage':3,'test:names':['a','b'],'other:thing':{x:1}}");
    assertEquals(Optional.of(3), extra.get(STAGE));
    assertEquals(Optional.of(List.of("a", "b")), extra.get(NAMES));
    assertEquals(3, extra.ids().size());
  }

  @Test
  @DisplayName("An entry that is missing or does not fit the codec reads as nothing")
  void unreadable() {
    final ExtraData extra = parse(ExtraData.CODEC, "{'test:stage':'three','test:lines':[1,'x',3]}");
    assertTrue(extra.has(STAGE));
    assertEquals(Optional.empty(), extra.get(STAGE));
    assertEquals(Optional.empty(), extra.get(LINES));
    assertFalse(extra.has(NAMES));
    assertEquals(Optional.empty(), extra.get(NAMES));
  }

  @Test
  @DisplayName("Entries nobody reads survive being sent and saved")
  void unknownEntriesAreKept() {
    final String json = "{\"other:thing\":{\"x\":1}}";
    final ExtraData sent =
        ExtraData.CODEC
            .parse(
                NbtOps.INSTANCE,
                ExtraData.CODEC
                    .encodeStart(NbtOps.INSTANCE, parse(ExtraData.CODEC, json))
                    .getOrThrow())
            .getOrThrow();
    assertEquals(json, ExtraData.CODEC.encodeStart(JsonOps.INSTANCE, sent).getOrThrow().toString());
  }

  @Test
  @DisplayName("Values can be put in, replaced, taken out and filled in from another set")
  void changes() {
    final ExtraData extra = ExtraData.EMPTY.with(STAGE, 1).with(STAGE, 2);
    assertEquals(Optional.of(2), extra.get(STAGE));
    assertEquals(ExtraData.EMPTY, extra.without(STAGE));
    final ExtraData filled =
        extra.withMissingFrom(ExtraData.EMPTY.with(STAGE, 9).with(NAMES, List.of("a")));
    assertEquals(Set.of(id("stage"), id("names")), filled.ids());
    assertEquals(Optional.of(2), filled.get(STAGE));
  }
}
