package com.grahambartley.shared.grapple;

import com.grahambartley.shared.grapple.network.PullEndedPayload;
import com.grahambartley.shared.grapple.network.PullStartedPayload;
import com.grahambartley.shared.grapple.server.FallGuard;
import com.grahambartley.shared.grapple.server.ServerPulls;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class GrappleMod implements ModInitializer {

  @Override
  public void onInitialize() {
    PayloadTypeRegistry.playS2C().register(PullStartedPayload.ID, PullStartedPayload.CODEC);
    PayloadTypeRegistry.playS2C().register(PullEndedPayload.ID, PullEndedPayload.CODEC);
    ServerPulls.register();
    FallGuard.register();
  }
}
