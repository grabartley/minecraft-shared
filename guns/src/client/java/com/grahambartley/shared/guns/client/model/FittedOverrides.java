package com.grahambartley.shared.guns.client.model;

import com.grahambartley.shared.guns.state.GunComponents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

final class FittedOverrides extends ModelOverrideList {

  private record Look(BakedModel gun, Map<String, Identifier> mods) {}

  private final Identifier id;
  private final BakedModel gun;
  private final GunModelFiles files;
  private final Function<Identifier, BakedModel> parts;
  private final Map<Identifier, Sprite> sprites;
  private final Map<Look, AssembledGunModel> looks = new ConcurrentHashMap<>();

  FittedOverrides(
      final Identifier id,
      final BakedModel gun,
      final GunModelFiles files,
      final Function<Identifier, BakedModel> parts,
      final Map<Identifier, Sprite> sprites) {
    super(null, null, List.of());
    this.id = id;
    this.gun = gun;
    this.files = files;
    this.parts = parts;
    this.sprites = sprites;
  }

  @Nullable
  @Override
  public BakedModel apply(
      final BakedModel model,
      final ItemStack stack,
      @Nullable final ClientWorld world,
      @Nullable final LivingEntity holder,
      final int seed) {
    final BakedModel chosen = gun.getOverrides().apply(gun, stack, world, holder, seed);
    if (chosen == null) {
      return null;
    }
    final Map<String, Identifier> mods = mods(stack);
    return chosen == gun && mods.isEmpty() ? model : fitted(chosen, mods);
  }

  BakedModel bare() {
    return assembled(new Look(gun, Map.of()), this, null);
  }

  private BakedModel fitted(final BakedModel chosen, final Map<String, Identifier> mods) {
    final AssembledGunModel standard =
        looks.computeIfAbsent(
            new Look(chosen, Map.of()), look -> assembled(look, ModelOverrideList.EMPTY, null));
    return mods.isEmpty()
        ? standard
        : looks.computeIfAbsent(
            new Look(chosen, mods), look -> assembled(look, ModelOverrideList.EMPTY, standard));
  }

  private AssembledGunModel assembled(
      final Look look,
      final ModelOverrideList overrides,
      @Nullable final AssembledGunModel standard) {
    final Map<String, GunModModel> fitted = new HashMap<>();
    look.mods().forEach((slot, mod) -> fitted.put(slot, files.mods().get(mod)));
    return new AssembledGunModel(
        look.gun(),
        GunAssembly.of(id, files.guns().get(id), fitted),
        parts,
        sprites,
        overrides,
        standard);
  }

  private Map<String, Identifier> mods(final ItemStack stack) {
    final Map<String, Identifier> mods = new HashMap<>();
    GunComponents.state(stack)
        .mods()
        .forEach(
            (slot, mod) -> {
              final Identifier item = Registries.ITEM.getId(mod.getItem());
              if (files.mods().containsKey(item)) {
                mods.put(slot, item);
              }
            });
    return mods;
  }
}
