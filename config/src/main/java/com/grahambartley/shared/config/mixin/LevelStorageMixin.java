package com.grahambartley.shared.config.mixin;

import com.grahambartley.shared.config.world.WorldConfigs;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.level.storage.LevelStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelStorage.class)
abstract class LevelStorageMixin {

  @Inject(method = "createSession", at = @At("RETURN"))
  private void grahambartleyConfig$openWorldConfig(
      final String directoryName, final CallbackInfoReturnable<LevelStorage.Session> info) {
    WorldConfigs.open(info.getReturnValue().getDirectory(WorldSavePath.ROOT));
  }

  @Inject(method = "createSessionWithoutSymlinkCheck", at = @At("RETURN"))
  private void grahambartleyConfig$openWorldConfigWithoutSymlinkCheck(
      final String directoryName, final CallbackInfoReturnable<LevelStorage.Session> info) {
    WorldConfigs.open(info.getReturnValue().getDirectory(WorldSavePath.ROOT));
  }
}
