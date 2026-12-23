package com.grahambartley.shared.journal.mixin;

import com.grahambartley.shared.journal.book.BookProgress;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.PlayerAdvancementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancementTracker.class)
abstract class PlayerAdvancementTrackerMixin {

  @Shadow private ServerPlayerEntity owner;

  @Inject(method = "grantCriterion", at = @At("RETURN"))
  private void gbJournal$tellOfOpenEntries(
      final AdvancementEntry advancement,
      final String criterion,
      final CallbackInfoReturnable<Boolean> granted) {
    if (granted.getReturnValueZ()
        && ((PlayerAdvancementTracker) (Object) this).getProgress(advancement).isDone()) {
      BookProgress.tellNextTick(this.owner);
    }
  }
}
