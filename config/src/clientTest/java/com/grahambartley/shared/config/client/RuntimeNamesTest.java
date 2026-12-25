package com.grahambartley.shared.config.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.spec.DeclaredSetting;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeNamesTest {

  @Test
  @DisplayName("each setting has its own names, and none until the mod gives them")
  void namesPerSetting() {
    final DeclaredSetting<String> microphone = DeclaredSetting.runtimeChoice("microphone");
    final DeclaredSetting<String> speaker = DeclaredSetting.runtimeChoice("speaker");
    RuntimeNames.register(microphone, () -> List.of("Webcam"));
    assertEquals(List.of("Webcam"), RuntimeNames.of(microphone));
    assertEquals(List.of(), RuntimeNames.of(speaker));
  }
}
