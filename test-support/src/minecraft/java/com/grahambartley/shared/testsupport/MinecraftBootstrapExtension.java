package com.grahambartley.shared.testsupport;

import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class MinecraftBootstrapExtension implements BeforeAllCallback {

  @Override
  public void beforeAll(final ExtensionContext context) {
    Thread.currentThread().setContextClassLoader(getClass().getClassLoader());
    SharedConstants.createGameVersion();
    Bootstrap.initialize();
  }
}
