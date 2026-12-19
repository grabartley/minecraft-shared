package com.grahambartley.shared.gametest.mixin;

import net.minecraft.test.GameTestState;
import net.minecraft.test.TestContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TestContext.class)
public interface TestContextAccessor {

  @Accessor("test")
  GameTestState getRunningGametest();
}
