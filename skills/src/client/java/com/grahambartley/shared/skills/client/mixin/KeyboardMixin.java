package com.grahambartley.shared.skills.client.mixin;

import com.grahambartley.shared.skills.client.screen.OpenTabs;
import net.minecraft.client.Keyboard;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
abstract class KeyboardMixin {

  @Inject(method = "onKey", at = @At("HEAD"))
  private void gbSkills$tellPressFromRepeat(
      final long window,
      final int key,
      final int scanCode,
      final int action,
      final int modifiers,
      final CallbackInfo ci) {
    if (action != GLFW.GLFW_RELEASE) {
      OpenTabs.keyDown(key, scanCode, action == GLFW.GLFW_REPEAT);
    }
  }
}
