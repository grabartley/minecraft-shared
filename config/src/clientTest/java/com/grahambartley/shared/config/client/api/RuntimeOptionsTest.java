package com.grahambartley.shared.config.client.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.client.RuntimeNames;
import com.grahambartley.shared.config.spec.Declared;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeOptionsTest {

  @Test
  @DisplayName("names are read each time, so one that turns up later is offered")
  void readsNamesEachTime() {
    final Setting<String> microphone = Setting.runtimeChoice("microphone");
    final List<String> plugged = new ArrayList<>(List.of("Webcam"));
    RuntimeOptions.register(microphone, () -> List.copyOf(plugged));
    assertEquals(List.of("Webcam"), RuntimeNames.of(Declared.setting(microphone)));
    plugged.add("Headset");
    assertEquals(List.of("Webcam", "Headset"), RuntimeNames.of(Declared.setting(microphone)));
  }
}
