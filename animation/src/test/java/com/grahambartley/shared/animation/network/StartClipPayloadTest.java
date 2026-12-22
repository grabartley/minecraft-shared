package com.grahambartley.shared.animation.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.animation.Animation;
import com.grahambartley.shared.animation.api.Clip;
import com.grahambartley.shared.animation.api.ClipChannel;
import com.grahambartley.shared.animation.api.ClipHand;
import com.grahambartley.shared.animation.api.ClipOption;
import com.grahambartley.shared.animation.api.ClipPlay;
import io.netty.buffer.Unpooled;
import java.util.Set;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StartClipPayloadTest {

  @Test
  @DisplayName("a started clip arrives with every option it was started with")
  void roundTrip() {
    final ClipPlay play =
        new ClipPlay(
            new Clip(Identifier.of("test", "entity/player"), "wave"),
            new ClipChannel(Identifier.of("test", "left"), -300),
            true,
            2,
            4,
            500,
            ClipHand.ONLY_OFF,
            Set.of(ClipOption.WAITS_FOR_BLEND, ClipOption.KEEPS_HANDS_STILL));
    final StartClipPayload sent = new StartClipPayload(70_000, play, 1200);
    final RegistryByteBuf buf =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
    StartClipPayload.CODEC.encode(buf, sent);
    assertEquals(sent, StartClipPayload.CODEC.decode(buf));
    assertEquals(0, buf.readableBytes());
    assertEquals(Animation.id("start_clip"), sent.getId().id());
  }
}
