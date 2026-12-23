package com.grahambartley.shared.skills.power;

import static com.grahambartley.shared.skills.TestData.id;
import static com.grahambartley.shared.skills.TestData.parse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlayerCooldownsTest {

  @Test
  @DisplayName("Cooldowns are saved by skill with the time they end")
  void saved() {
    final Map<Identifier, Cooldown> running = Map.of(id("a"), new Cooldown(500, 100));
    final String json =
        PlayerCooldowns.CODEC.encodeStart(JsonOps.INSTANCE, running).getOrThrow().toString();
    assertEquals("{\"test:a\":{\"ready_at\":500,\"length\":100}}", json);
    assertEquals(running, parse(PlayerCooldowns.CODEC, json));
  }

  @Test
  @DisplayName("Starting one drops those that are over, and a cooldown of 0 ends one")
  void starts() {
    final Map<Identifier, Cooldown> running =
        Map.of(id("over"), new Cooldown(100, 50), id("a"), new Cooldown(300, 200));
    assertEquals(
        Map.of(id("a"), new Cooldown(300, 200), id("b"), new Cooldown(260, 60)),
        PlayerCooldowns.started(running, Map.of(id("b"), new Cooldown(260, 60)), 200));
    assertEquals(
        Map.of(), PlayerCooldowns.started(running, Map.of(id("a"), new Cooldown(200, 0)), 200));
  }

  @Test
  @DisplayName("Old cooldowns are taken over with what is left, unless a later one is running")
  void adopts() {
    final Map<Identifier, Cooldown> running =
        Map.of(id("a"), new Cooldown(900, 700), id("b"), new Cooldown(300, 100));
    assertEquals(
        Map.of(
            id("a"), new Cooldown(900, 700),
            id("b"), new Cooldown(400, 200),
            id("c"), new Cooldown(250, 50)),
        PlayerCooldowns.adopted(
            running, Map.of(id("a"), 500L, id("b"), 400L, id("c"), 250L, id("over"), 150L), 200));
  }
}
