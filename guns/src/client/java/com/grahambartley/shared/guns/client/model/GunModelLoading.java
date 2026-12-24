package com.grahambartley.shared.guns.client.model;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.ModelRotation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class GunModelLoading {

  private GunModelLoading() {}

  public static void register() {
    PreparableModelLoadingPlugin.register(
        (manager, executor) ->
            CompletableFuture.supplyAsync(() -> GunModelFiles.load(manager), executor),
        GunModelLoading::load);
  }

  private static void load(final GunModelFiles files, final ModelLoadingPlugin.Context context) {
    context.addModels(files.parts());
    context
        .modifyModelAfterBake()
        .register(
            ModelModifier.WRAP_PHASE, (model, baking) -> withFittedMods(model, baking, files));
  }

  @Nullable
  private static BakedModel withFittedMods(
      @Nullable final BakedModel model,
      final ModelModifier.AfterBake.Context baking,
      final GunModelFiles files) {
    final ModelIdentifier item = baking.topLevelId();
    if (model == null
        || item == null
        || !item.equals(ModelIdentifier.ofInventoryVariant(item.id()))
        || !files.guns().containsKey(item.id())) {
      return model;
    }
    final Map<Identifier, BakedModel> parts = new HashMap<>();
    files.parts().forEach(part -> parts.put(part, baking.baker().bake(part, ModelRotation.X0_Y0)));
    final Map<Identifier, Sprite> sprites = new HashMap<>();
    files.textures().forEach(texture -> sprites.put(texture, sprite(baking, texture)));
    return new FittedOverrides(item.id(), model, files, parts::get, sprites).bare();
  }

  private static Sprite sprite(
      final ModelModifier.AfterBake.Context baking, final Identifier texture) {
    return baking
        .textureGetter()
        .apply(new SpriteIdentifier(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE, texture));
  }
}
