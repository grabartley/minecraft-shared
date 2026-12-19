package com.grahambartley.shared.gametest.mixin;

import java.util.Collection;
import net.minecraft.test.GameTestState;
import net.minecraft.test.TestListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameTestState.class)
public interface GameTestStateAccessor {

  @Accessor("listeners")
  Collection<TestListener> getTestListeners();
}
