package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.IllagerEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.VillagerEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HumanoidPartsTest {

  @Test
  @DisplayName("a biped mob maps each body part to its own model part, with the hat on the head")
  void biped() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    final HumanoidParts parts = HumanoidParts.of(zombie).orElseThrow();
    assertSame(zombie.body, parts.body());
    assertSame(zombie.head, parts.limb(BodyPart.HEAD));
    assertSame(zombie.rightArm, parts.limb(BodyPart.RIGHT_ARM));
    assertSame(zombie.leftArm, parts.limb(BodyPart.LEFT_ARM));
    assertSame(zombie.rightLeg, parts.limb(BodyPart.RIGHT_LEG));
    assertSame(zombie.leftLeg, parts.limb(BodyPart.LEFT_LEG));
    assertEquals(List.of(zombie.hat), parts.layers(BodyPart.HEAD));
    assertEquals(List.of(), parts.layers(BodyPart.RIGHT_ARM));
    assertTrue(parts.crossedArms().isEmpty());
  }

  @Test
  @DisplayName("a player model adds its sleeves and trouser layers to the limbs they cover")
  void player() {
    final PlayerEntityModel<LivingEntity> player = TestModels.player();
    final HumanoidParts parts = HumanoidParts.of(player).orElseThrow();
    assertEquals(List.of(player.rightSleeve), parts.layers(BodyPart.RIGHT_ARM));
    assertEquals(List.of(player.leftSleeve), parts.layers(BodyPart.LEFT_ARM));
    assertEquals(List.of(player.rightPants), parts.layers(BodyPart.RIGHT_LEG));
    assertEquals(List.of(player.leftPants), parts.layers(BodyPart.LEFT_LEG));
  }

  @Test
  @DisplayName("an illager maps its own parts and keeps the crossed arms apart")
  void illager() {
    final IllagerEntityModel<IllagerEntity> illager = TestModels.illager();
    final ModelPart root = illager.getPart();
    final HumanoidParts parts = HumanoidParts.of(illager).orElseThrow();
    assertSame(root.getChild(EntityModelPartNames.BODY), parts.body());
    assertSame(illager.getHead(), parts.limb(BodyPart.HEAD));
    assertSame(root.getChild(EntityModelPartNames.RIGHT_ARM), parts.limb(BodyPart.RIGHT_ARM));
    assertSame(root.getChild(EntityModelPartNames.LEFT_ARM), parts.limb(BodyPart.LEFT_ARM));
    assertSame(root.getChild(EntityModelPartNames.RIGHT_LEG), parts.limb(BodyPart.RIGHT_LEG));
    assertSame(root.getChild(EntityModelPartNames.LEFT_LEG), parts.limb(BodyPart.LEFT_LEG));
    assertSame(root.getChild(EntityModelPartNames.ARMS), parts.crossedArms().orElseThrow());
  }

  @Test
  @DisplayName("a villager maps its arms apart to the arms and keeps the crossed arms apart")
  void villager() {
    final VillagerResemblingModel<VillagerEntity> villager = TestModels.villager();
    final ModelPart root = villager.getPart();
    final HumanoidParts parts = HumanoidParts.of(villager).orElseThrow();
    assertSame(root.getChild(EntityModelPartNames.BODY), parts.body());
    assertSame(root.getChild(EntityModelPartNames.HEAD), parts.limb(BodyPart.HEAD));
    assertSame(root.getChild(VillagerArms.RIGHT), parts.limb(BodyPart.RIGHT_ARM));
    assertSame(root.getChild(VillagerArms.LEFT), parts.limb(BodyPart.LEFT_ARM));
    assertSame(root.getChild(EntityModelPartNames.RIGHT_LEG), parts.limb(BodyPart.RIGHT_LEG));
    assertSame(root.getChild(EntityModelPartNames.LEFT_LEG), parts.limb(BodyPart.LEFT_LEG));
    assertSame(root.getChild(EntityModelPartNames.ARMS), parts.crossedArms().orElseThrow());
  }

  @Test
  @DisplayName("a villager model built without the arms apart has no parts")
  void villagerWithoutArmsApart() {
    assertTrue(HumanoidParts.of(TestModels.villagerWithoutArmsApart()).isEmpty());
  }

  @Test
  @DisplayName("a model without a humanoid body has no parts")
  void notHumanoid() {
    assertTrue(HumanoidParts.of(TestModels.cow()).isEmpty());
  }
}
