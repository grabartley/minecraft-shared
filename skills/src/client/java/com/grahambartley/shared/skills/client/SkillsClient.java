package com.grahambartley.shared.skills.client;

import com.grahambartley.shared.skills.client.bar.PowerBarHud;
import com.grahambartley.shared.skills.client.bar.PowerKeys;
import com.grahambartley.shared.skills.client.cue.RunningCues;
import net.fabricmc.api.ClientModInitializer;

public final class SkillsClient implements ClientModInitializer {

  @Override
  public void onInitializeClient() {
    PowerKeys.register();
    PowerBarHud.register();
    RunningCues.register();
  }
}
