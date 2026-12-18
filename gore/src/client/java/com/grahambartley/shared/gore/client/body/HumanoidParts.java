package com.grahambartley.shared.gore.client.body;

import com.grahambartley.shared.gore.body.BodyPart;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.IllagerEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;

public record HumanoidParts(
    ModelPart body,
    Map<BodyPart, ModelPart> limbs,
    Map<BodyPart, List<ModelPart>> layers,
    Optional<ModelPart> crossedArms) {

  public HumanoidParts {
    limbs = Map.copyOf(limbs);
    layers = Map.copyOf(layers);
  }

  public static Optional<HumanoidParts> of(final EntityModel<?> model) {
    if (model instanceof BipedEntityModel<?> biped) {
      return Optional.of(biped(biped));
    }
    if (model instanceof IllagerEntityModel<?> illager) {
      return Optional.of(illager(illager.getPart()));
    }
    if (model instanceof VillagerResemblingModel<?> villager
        && VillagerArms.present(villager.getPart())) {
      return Optional.of(villager(villager.getPart()));
    }
    return Optional.empty();
  }

  public static HumanoidParts biped(final BipedEntityModel<?> model) {
    final Map<BodyPart, List<ModelPart>> layers = new EnumMap<>(BodyPart.class);
    layers.put(BodyPart.HEAD, List.of(model.hat));
    if (model instanceof PlayerEntityModel<?> player) {
      layers.put(BodyPart.RIGHT_ARM, List.of(player.rightSleeve));
      layers.put(BodyPart.LEFT_ARM, List.of(player.leftSleeve));
      layers.put(BodyPart.RIGHT_LEG, List.of(player.rightPants));
      layers.put(BodyPart.LEFT_LEG, List.of(player.leftPants));
    }
    return new HumanoidParts(
        model.body,
        limbs(model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg),
        layers,
        Optional.empty());
  }

  static HumanoidParts illager(final ModelPart root) {
    return new HumanoidParts(
        root.getChild(EntityModelPartNames.BODY),
        limbs(
            root.getChild(EntityModelPartNames.HEAD),
            root.getChild(EntityModelPartNames.RIGHT_ARM),
            root.getChild(EntityModelPartNames.LEFT_ARM),
            root.getChild(EntityModelPartNames.RIGHT_LEG),
            root.getChild(EntityModelPartNames.LEFT_LEG)),
        Map.of(),
        Optional.of(root.getChild(EntityModelPartNames.ARMS)));
  }

  static HumanoidParts villager(final ModelPart root) {
    return new HumanoidParts(
        root.getChild(EntityModelPartNames.BODY),
        limbs(
            root.getChild(EntityModelPartNames.HEAD),
            root.getChild(VillagerArms.RIGHT),
            root.getChild(VillagerArms.LEFT),
            root.getChild(EntityModelPartNames.RIGHT_LEG),
            root.getChild(EntityModelPartNames.LEFT_LEG)),
        Map.of(),
        Optional.of(root.getChild(EntityModelPartNames.ARMS)));
  }

  private static Map<BodyPart, ModelPart> limbs(
      final ModelPart head,
      final ModelPart rightArm,
      final ModelPart leftArm,
      final ModelPart rightLeg,
      final ModelPart leftLeg) {
    final Map<BodyPart, ModelPart> limbs = new EnumMap<>(BodyPart.class);
    limbs.put(BodyPart.HEAD, head);
    limbs.put(BodyPart.RIGHT_ARM, rightArm);
    limbs.put(BodyPart.LEFT_ARM, leftArm);
    limbs.put(BodyPart.RIGHT_LEG, rightLeg);
    limbs.put(BodyPart.LEFT_LEG, leftLeg);
    return limbs;
  }

  public ModelPart limb(final BodyPart part) {
    return limbs.get(part);
  }

  public List<ModelPart> layers(final BodyPart part) {
    return layers.getOrDefault(part, List.of());
  }
}
