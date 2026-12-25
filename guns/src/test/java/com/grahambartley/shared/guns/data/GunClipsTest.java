package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.animation.api.Clip;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GunClipsTest {

  private static final Clip HIP = clip("hip");
  private static final Clip AIMED = clip("aimed");

  private static Clip clip(final String name) {
    return new Clip(Identifier.of("test", "pistol"), name);
  }

  private static DataResult<GunClips> parse(final String json) {
    return GunClips.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
  }

  @Test
  @DisplayName("each named clip reads from data")
  void reads() {
    assertEquals(
        new GunClips(Map.of(GunClip.HIP_IDLE, HIP, GunClip.AIMED_IDLE, AIMED)),
        parse("{\"hip_idle\": \"test:pistol#hip\", \"aimed_idle\": \"test:pistol#aimed\"}")
            .getOrThrow());
  }

  @Test
  @DisplayName("a misspelt clip name is refused")
  void misspelt() {
    assertTrue(parse("{\"hip_idel\": \"test:pistol#hip\"}").isError());
  }

  @Test
  @DisplayName("a missing clip falls back through its stand-ins")
  void standsIn() {
    final GunClips hipOnly = new GunClips(Map.of(GunClip.HIP_IDLE, HIP));
    assertEquals(Optional.of(HIP), hipOnly.find(GunClip.EMPTY_AIMED_IDLE));
    assertEquals(Optional.empty(), hipOnly.find(GunClip.SPRINT));
    final GunClips hipShot = new GunClips(Map.of(GunClip.HIP_FIRE, HIP));
    assertEquals(Optional.of(HIP), hipShot.find(GunClip.AIMED_FIRE));
  }

  @Test
  @DisplayName("the nearest stand-in wins")
  void nearest() {
    final GunClips both = new GunClips(Map.of(GunClip.HIP_IDLE, HIP, GunClip.AIMED_IDLE, AIMED));
    assertEquals(Optional.of(AIMED), both.find(GunClip.AIMED_WALK));
    assertEquals(Optional.of(HIP), both.find(GunClip.HIP_WALK));
  }
}
