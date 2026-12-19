package com.grahambartley.shared.config.client;

import com.grahambartley.shared.config.network.ConfigReplyPayload;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public final class PendingEdits {

  private static final AtomicInteger NEXT = new AtomicInteger();
  private static final Map<Integer, Consumer<ConfigReplyPayload>> WAITING =
      new ConcurrentHashMap<>();

  private PendingEdits() {}

  public static int await(final Consumer<ConfigReplyPayload> onReply) {
    final int id = NEXT.updateAndGet(value -> value == Integer.MAX_VALUE ? 0 : value + 1);
    WAITING.put(id, onReply);
    return id;
  }

  public static void forget(final int id) {
    WAITING.remove(id);
  }

  public static void reply(final ConfigReplyPayload reply) {
    if (reply.requestId() == ConfigReplyPayload.UNKNOWN_REQUEST) {
      Map.copyOf(WAITING)
          .forEach(
              (id, waiting) -> {
                WAITING.remove(id);
                waiting.accept(reply);
              });
      return;
    }
    final Consumer<ConfigReplyPayload> waiting = WAITING.remove(reply.requestId());
    if (waiting != null) {
      waiting.accept(reply);
    }
  }

  public static void clear() {
    WAITING.clear();
  }
}
