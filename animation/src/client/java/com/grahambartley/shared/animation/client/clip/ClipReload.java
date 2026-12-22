package com.grahambartley.shared.animation.client.clip;

import com.grahambartley.shared.animation.Animation;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public final class ClipReload implements SimpleSynchronousResourceReloadListener {

  private static final Identifier ID = Animation.id("clips");

  @Override
  public Identifier getFabricId() {
    return ID;
  }

  @Override
  public void reload(final ResourceManager manager) {
    ClipFiles.LOADED.reloaded();
  }
}
