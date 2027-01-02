package com.grahambartley.shared.guns.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.guns.api.Hands;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class GunClipsTest {

  private static final Clip HIP = clip("hip");
  private static final Clip AIMED = clip("aimed");

  private static Clip clip(final String name) {
    return new Clip(Identifier.of("test", "pistol"), name);
  }

  private static Clip builtIn(final String file, final String name) {
    return new Clip(Identifier.of("gb_guns", file), name);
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

  @ParameterizedTest(name = "a gun held in {0} hand(s): {1}")
  @CsvSource({"ONE, one_handed", "TWO, two_handed"})
  @DisplayName("a gun that names no clips gets the built-in clip for every action")
  void namesNone(final Hands hands, final String file) {
    for (final GunClip clip : GunClip.values()) {
      assertEquals(builtIn(file, clip.asString()), GunClips.NONE.of(clip, hands));
    }
    assertEquals(builtIn(file, "load_round"), GunClips.loadRound(hands));
  }

  @ParameterizedTest(name = "naming {0}")
  @EnumSource(GunClip.class)
  @DisplayName("naming one clip changes that clip only")
  void namesOne(final GunClip named) {
    final GunClips clips = new GunClips(Map.of(named, HIP));
    for (final GunClip clip : GunClip.values()) {
      assertEquals(
          clip == named ? HIP : builtIn("one_handed", clip.asString()), clips.of(clip, Hands.ONE));
    }
  }

  @ParameterizedTest
  @EnumSource(Hands.class)
  @DisplayName("a gun that names every clip plays only its own")
  void namesAll(final Hands hands) {
    final GunClips clips =
        new GunClips(
            Arrays.stream(GunClip.values())
                .collect(Collectors.toMap(Function.identity(), clip -> clip(clip.asString()))));
    for (final GunClip clip : GunClip.values()) {
      assertEquals(clip(clip.asString()), clips.of(clip, hands));
    }
  }
}
