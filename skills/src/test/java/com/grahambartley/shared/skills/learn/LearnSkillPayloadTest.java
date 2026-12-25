package com.grahambartley.shared.skills.learn;

import static com.grahambartley.shared.skills.TestData.id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.shared.skills.network.SkillIds;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class LearnSkillPayloadTest {

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
  }

  @Test
  @DisplayName("The skill and rank arrive as they were sent")
  void roundTrip() {
    final RegistryByteBuf buffer = buffer();
    final LearnSkillPayload sent = new LearnSkillPayload(id("path/skill"), 2);
    LearnSkillPayload.CODEC.encode(buffer, sent);
    assertEquals(sent, LearnSkillPayload.CODEC.decode(buffer));
  }

  @Test
  @DisplayName("An id longer than any real one is not read")
  void tooLong() {
    final RegistryByteBuf buffer = buffer();
    buffer.writeString("test:" + "a".repeat(SkillIds.MAX_LENGTH));
    buffer.writeVarInt(1);
    assertThrows(DecoderException.class, () -> LearnSkillPayload.CODEC.decode(buffer));
  }
}
