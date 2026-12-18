package com.grahambartley.shared.gore.mixin;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MobEntity.class)
public interface MobEntityAccessor {

  @Invoker("getDropChance")
  float grahambartleyGore$dropChance(EquipmentSlot slot);
}
