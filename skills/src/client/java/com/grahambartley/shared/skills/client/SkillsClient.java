package com.grahambartley.shared.skills.client;

import com.grahambartley.shared.skills.client.bar.PowerBarHud;
import com.grahambartley.shared.skills.client.bar.PowerKeys;
import com.grahambartley.shared.skills.client.cue.RunningCues;
import com.grahambartley.shared.skills.client.screen.OpenTabs;
import net.fabricmc.api.ClientModInitializer;

public final class SkillsClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    OpenTabs.register();
    PowerKeys.register();
    PowerBarHud.register();
    RunningCues.register();
  }
}
