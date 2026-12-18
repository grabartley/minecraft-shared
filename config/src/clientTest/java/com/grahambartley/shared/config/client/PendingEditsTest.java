package com.grahambartley.shared.config.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.config.network.ConfigReplyPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PendingEditsTest {

  private final List<ConfigReplyPayload> heard = new ArrayList<>();

  @AfterEach
  void clear() {
    PendingEdits.clear();
  }

  @Test
  @DisplayName("a reply reaches only the request it answers, once")
  void matchesRequest() {
    final int first = PendingEdits.await(heard::add);
    final int second = PendingEdits.await(reply -> {});
    final ConfigReplyPayload reply = new ConfigReplyPayload("m", first, Optional.empty());
    PendingEdits.reply(reply);
    PendingEdits.reply(reply);
    assertEquals(List.of(reply), heard);
    assertTrue(first != second);
  }

  @Test
  @DisplayName("a reply to an unreadable request answers everyone still waiting")
  void unknownRequest() {
    PendingEdits.await(heard::add);
    PendingEdits.await(heard::add);
    PendingEdits.reply(
        new ConfigReplyPayload(
            "", ConfigReplyPayload.UNKNOWN_REQUEST, Optional.of(Text.literal("bad"))));
    assertEquals(2, heard.size());
  }

  @Test
  @DisplayName("a forgotten request hears nothing")
  void forget() {
    final int id = PendingEdits.await(heard::add);
    PendingEdits.forget(id);
    PendingEdits.reply(new ConfigReplyPayload("m", id, Optional.empty()));
    assertTrue(heard.isEmpty());
  }
}
