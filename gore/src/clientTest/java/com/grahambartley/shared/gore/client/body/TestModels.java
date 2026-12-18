package com.grahambartley.shared.gore.client.body;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.CowEntityModel;
import net.minecraft.client.render.entity.model.IllagerEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.SkeletonEntityModel;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;

public final class TestModels {

  private TestModels() {}

  public static ZombieEntityModel<ZombieEntity> zombie() {
    return new ZombieEntityModel<>(
        TexturedModelData.of(BipedEntityModel.getModelData(Dilation.NONE, 0.0F), 64, 64)
            .createModel());
  }

  public static PlayerEntityModel<LivingEntity> player() {
    return new PlayerEntityModel<>(
        TexturedModelData.of(PlayerEntityModel.getTexturedModelData(Dilation.NONE, false), 64, 64)
            .createModel(),
        false);
  }

  public static IllagerEntityModel<IllagerEntity> illager() {
    return new IllagerEntityModel<>(IllagerEntityModel.getTexturedModelData().createModel());
  }

  public static VillagerResemblingModel<VillagerEntity> villager() {
    final ModelData data = VillagerResemblingModel.getModelData();
    VillagerArms.addTo(data.getRoot());
    final ModelPart root = TexturedModelData.of(data, 64, 64).createModel();
    VillagerArms.rest(root);
    return new VillagerResemblingModel<>(root);
  }

  public static VillagerResemblingModel<VillagerEntity> villagerWithoutArmsApart() {
    return new VillagerResemblingModel<>(
        TexturedModelData.of(VillagerResemblingModel.getModelData(), 64, 64).createModel());
  }

  public static SkeletonEntityModel<SkeletonEntity> skeleton() {
    return new SkeletonEntityModel<>(SkeletonEntityModel.getTexturedModelData().createModel());
  }

  public static CowEntityModel<CowEntity> cow() {
    return new CowEntityModel<>(CowEntityModel.getTexturedModelData().createModel());
  }
}
