package com.grahambartley.shared.guns.mixin;

import com.grahambartley.shared.guns.settings.GunSettingsStore;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.level.storage.LevelStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelStorage.class)
abstract class LevelStorageMixin {

  @Inject(
      method = {"createSession", "createSessionWithoutSymlinkCheck"},
      at = @At("RETURN"))
  private void grahambartleyGuns$openGunSettings(
      final String directoryName, final CallbackInfoReturnable<LevelStorage.Session> info) {
    GunSettingsStore.open(info.getReturnValue().getDirectory(WorldSavePath.ROOT));
  }
}
