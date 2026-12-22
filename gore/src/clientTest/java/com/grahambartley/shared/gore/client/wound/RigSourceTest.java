package com.grahambartley.shared.gore.client.wound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.gore.client.api.PieceScale;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

class RigSourceTest {

  private static final Identifier PLAIN_GEO = Identifier.of("test", "geo/plain.geo.json");
  private static final Identifier RENDERER_GEO = Identifier.of("test", "geo/renderer.geo.json");
  private static final Identifier PLAIN_TEXTURE = Identifier.of("test", "textures/plain.png");
  private static final Identifier RENDERER_TEXTURE = Identifier.of("test", "textures/renderer.png");

  private final Animatable animatable = new Animatable();
  private final Renderer renderer = new Renderer(new Model());

  @Test
  @DisplayName("a GeckoLib rig takes the model and texture its renderer asks for")
  void geoUsesTheRenderersModelAndTexture() {
    final RigSource source = RigSource.geo(renderer, animatable, PieceScale.ONE);

    assertEquals(RENDERER_GEO, source.geo());
    assertEquals(RENDERER_TEXTURE, source.texture());
  }

  @Test
  @DisplayName("a GeckoLib rig keeps the draw scale it is given")
  void geoKeepsTheScale() {
    final PieceScale scale = new PieceScale(1.5F, 0.75F);

    assertEquals(scale, RigSource.geo(renderer, animatable, scale).scale());
  }

  private static final class Animatable implements GeoAnimatable {

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
      throw new UnsupportedOperationException();
    }

    @Override
    public double getTick(final Object object) {
      return 0.0D;
    }
  }

  private static final class Model extends GeoModel<Animatable> {

    @Override
    public Identifier getModelResource(final Animatable animatable) {
      return PLAIN_GEO;
    }

    @Override
    public Identifier getModelResource(
        final Animatable animatable, final GeoRenderer<Animatable> renderer) {
      return RENDERER_GEO;
    }

    @Override
    public Identifier getTextureResource(final Animatable animatable) {
      return PLAIN_TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(final Animatable animatable) {
      throw new UnsupportedOperationException();
    }
  }

  private record Renderer(GeoModel<Animatable> getGeoModel) implements GeoRenderer<Animatable> {

    @Override
    public Identifier getTextureLocation(final Animatable animatable) {
      return RENDERER_TEXTURE;
    }

    @Override
    public Animatable getAnimatable() {
      throw new UnsupportedOperationException();
    }

    @Override
    public void fireCompileRenderLayersEvent() {}

    @Override
    public boolean firePreRenderEvent(
        final MatrixStack poseStack,
        final BakedGeoModel model,
        final VertexConsumerProvider bufferSource,
        final float partialTick,
        final int packedLight) {
      return true;
    }

    @Override
    public void firePostRenderEvent(
        final MatrixStack poseStack,
        final BakedGeoModel model,
        final VertexConsumerProvider bufferSource,
        final float partialTick,
        final int packedLight) {}

    @Override
    public void updateAnimatedTextureFrame(final Animatable animatable) {}
  }
}
