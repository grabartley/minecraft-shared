package com.grahambartley.shared.config.client.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.TestSpecs;
import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.client.RuntimeNames;
import com.grahambartley.shared.config.spec.DeclaredSetting;
import com.grahambartley.shared.config.spec.DeclaredSpec;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientConfigCommandsTest {

  @Test
  @DisplayName("the client tree follows the client group, layout and names of its spec")
  void followsTheSpec() {
    final DeclaredSetting<String> speaker = DeclaredSetting.runtimeChoice("speaker");
    final DeclaredSpec spec =
        DeclaredSpec.builder("client_tree")
            .clientCommandGroup("config")
            .clientCommandLayout(CommandLayout.KEYS)
            .clientSection("sound", speaker)
            .build();
    RuntimeNames.register(speaker, () -> List.of("Headset"));
    final ClientConfigCommands commands = new ClientConfigCommands(spec);
    assertEquals("/client_treeclient config", commands.path());
    assertEquals(CommandLayout.KEYS, commands.layout());
    assertEquals(List.of("Headset"), commands.names(speaker));
  }

  @Test
  @DisplayName("a spec that names no group or layout keeps its sections on the client root")
  void plainSpec() {
    final TestSpecs specs = new TestSpecs();
    final ClientConfigCommands commands = new ClientConfigCommands(specs.spec);
    assertEquals(Optional.empty(), commands.group());
    assertEquals(CommandLayout.SECTIONS, commands.layout());
    assertEquals(List.of(), commands.names(specs.volume));
  }
}
