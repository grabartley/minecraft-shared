package com.grahambartley.shared.controls.client.mixin;

import com.grahambartley.shared.controls.client.impl.KeyDispatch;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Map;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyBinding.class)
abstract class KeyBindingMixin {

  @WrapOperation(
      method = "onKeyPressed",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
  private static Object gbControls$countTheChosenBinding(
      final Map<?, ?> bindings, final Object key, final Operation<Object> original) {
    return KeyDispatch.client()
        .countTarget((InputUtil.Key) key, (KeyBinding) original.call(bindings, key));
  }

  @WrapOperation(
      method = "setKeyPressed",
      at =
          @At(
              value = "INVOKE",
              target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
  private static Object gbControls$pressTheChosenBinding(
      final Map<?, ?> bindings,
      final Object key,
      final Operation<Object> original,
      @Local(argsOnly = true) final boolean pressed) {
    return KeyDispatch.client()
        .pressTarget((InputUtil.Key) key, pressed, (KeyBinding) original.call(bindings, key));
  }

  @WrapOperation(
      method = "updatePressedStates",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/KeyBinding;setPressed(Z)V"))
  private static void gbControls$refreshOnlyTheChosenBinding(
      final KeyBinding binding, final boolean keyDown, final Operation<Void> original) {
    original.call(binding, KeyDispatch.client().refreshedState(binding, keyDown));
  }

  @Inject(method = "unpressAll", at = @At("TAIL"))
  private static void gbControls$forgetHeldKeys(final CallbackInfo info) {
    KeyDispatch.client().afterUnpressAll();
  }

  @ModifyReturnValue(method = "matchesKey", at = @At("RETURN"))
  private boolean gbControls$matchKeyOnlyWhenChosen(final boolean matches) {
    return matches && KeyDispatch.client().allows((KeyBinding) (Object) this);
  }

  @ModifyReturnValue(method = "matchesMouse", at = @At("RETURN"))
  private boolean gbControls$matchMouseOnlyWhenChosen(final boolean matches) {
    return matches && KeyDispatch.client().allows((KeyBinding) (Object) this);
  }
}
