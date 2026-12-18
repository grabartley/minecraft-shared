package com.grahambartley.shared.gore.mixin;

import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerEntity.class)
public interface PlayerEntityAccessor {

  @Accessor("MAIN_ARM")
  static TrackedData<Byte> grahambartleyGore$mainArm() {
    throw new AssertionError();
  }
}
