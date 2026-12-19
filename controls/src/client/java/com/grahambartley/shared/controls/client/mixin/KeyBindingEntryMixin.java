package com.grahambartley.shared.controls.client.mixin;

import com.grahambartley.shared.controls.client.impl.KeyDispatch;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screen.option.ControlsListWidget;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ControlsListWidget.KeyBindingEntry.class)
abstract class KeyBindingEntryMixin {

  @WrapOperation(
      method = "update",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/option/KeyBinding;equals(Lnet/minecraft/client/option/KeyBinding;)Z"))
  private boolean gbControls$markOnlyRealTies(
      final KeyBinding binding, final KeyBinding other, final Operation<Boolean> original) {
    return original.call(binding, other) && KeyDispatch.client().ties(binding, other);
  }
}
