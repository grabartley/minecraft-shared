package com.grahambartley.shared.gametest.mixin;

import com.google.common.collect.Iterators;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.Object2LongArrayMap;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterators;
import net.minecraft.test.GameTestState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestState.class)
abstract class GameTestStateMixin {

  @Shadow @Final @Mutable private Object2LongMap<Runnable> ticksByRunnables;

  @Inject(method = "<init>", at = @At("RETURN"))
  private void gbGametest$keepTasksInOrder(CallbackInfo ci) {
    ticksByRunnables = new Object2LongArrayMap<>();
  }

  @ModifyExpressionValue(
      method = "tickTests",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lit/unimi/dsi/fastutil/objects/ObjectSet;iterator()Lit/unimi/dsi/fastutil/objects/ObjectIterator;"))
  private ObjectIterator<Object2LongMap.Entry<Runnable>> gbGametest$leaveAddedTasksForTheNextTick(
      ObjectIterator<Object2LongMap.Entry<Runnable>> walk) {
    return ObjectIterators.asObjectIterator(Iterators.limit(walk, ticksByRunnables.size()));
  }
}
