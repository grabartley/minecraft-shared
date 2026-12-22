package com.grahambartley.shared.gore.client.wound;

import com.grahambartley.shared.gore.client.api.DrawScale;
import com.grahambartley.shared.gore.client.api.PieceScale;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

public record RigSource(Identifier geo, Identifier texture, PieceScale scale) {

  @SuppressWarnings({"rawtypes", "unchecked"})
  public static Optional<RigSource> of(final LivingEntity entity) {
    if (entity instanceof AbstractClientPlayerEntity player) {
      final SkinTextures skin = player.getSkinTextures();
      return Optional.of(
          new RigSource(
              PlayerRig.geo(skin.model() == SkinTextures.Model.SLIM),
              skin.texture(),
              PieceScale.uniform(PlayerRig.VANILLA_SCALE).times(player.getScale())));
    }
    if (entity instanceof GeoAnimatable animatable
        && MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(entity)
            instanceof GeoEntityRenderer renderer) {
      return Optional.of(
          geo(
              renderer,
              animatable,
              (renderer instanceof DrawScale scaled ? scaled.drawScale(entity) : PieceScale.ONE)
                  .times(entity.getScale())));
    }
    return Optional.empty();
  }

  static <T extends GeoAnimatable> RigSource geo(
      final GeoRenderer<T> renderer, final T animatable, final PieceScale scale) {
    return new RigSource(
        renderer.getGeoModel().getModelResource(animatable, renderer),
        renderer.getTextureLocation(animatable),
        scale);
  }
}
