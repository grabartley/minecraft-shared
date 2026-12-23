package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.data.GunTags;
import com.grahambartley.shared.guns.data.ImpactKind;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

public final class Impacts {

  static final double OFF_FACE = 0.05;
  static final double SPARK_SPEED = 0.3;
  static final double SPLASH_SPREAD = 0.1;
  static final int EXTRAS_PER_CHIP = 2;

  private static final List<ImpactKind> TAGGED =
      List.of(
          ImpactKind.METAL, ImpactKind.GLASS, ImpactKind.WOOD, ImpactKind.DIRT, ImpactKind.STONE);

  private static final Set<BlockSoundGroup> METAL =
      Set.of(
          BlockSoundGroup.METAL,
          BlockSoundGroup.COPPER,
          BlockSoundGroup.COPPER_BULB,
          BlockSoundGroup.COPPER_GRATE,
          BlockSoundGroup.ANVIL,
          BlockSoundGroup.CHAIN,
          BlockSoundGroup.LANTERN,
          BlockSoundGroup.NETHERITE,
          BlockSoundGroup.HEAVY_CORE,
          BlockSoundGroup.VAULT,
          BlockSoundGroup.TRIAL_SPAWNER);

  record Chips(int count, double spread, double speed) {}

  private final ServerWorld world;
  private final FeelSounds sounds;
  private final Chips chips;
  private final Set<Identifier> heard = new HashSet<>();

  Impacts(final ServerWorld world, final FeelSounds sounds, final Chips chips) {
    this.world = world;
    this.sounds = sounds;
    this.chips = chips;
  }

  public static Optional<ImpactKind> kind(final BlockState state) {
    for (final ImpactKind kind : TAGGED) {
      if (state.isIn(GunTags.impact(kind))) {
        return Optional.of(kind);
      }
    }
    if (METAL.contains(state.getSoundGroup())) {
      return Optional.of(ImpactKind.METAL);
    }
    if (state.getSoundGroup() == BlockSoundGroup.GLASS) {
      return Optional.of(ImpactKind.GLASS);
    }
    if (state.isIn(BlockTags.AXE_MINEABLE)) {
      return Optional.of(ImpactKind.WOOD);
    }
    if (state.isIn(BlockTags.SHOVEL_MINEABLE)) {
      return Optional.of(ImpactKind.DIRT);
    }
    return state.isIn(BlockTags.PICKAXE_MINEABLE)
        ? Optional.of(ImpactKind.STONE)
        : Optional.empty();
  }

  void block(final BlockPos pos, final Vec3d at, final Vec3d from) {
    final BlockState state = world.getBlockState(pos);
    if (state.isAir()) {
      return;
    }
    final Vec3d off = at.add(from.subtract(at).normalize().multiply(OFF_FACE));
    show(new BlockStateParticleEffect(ParticleTypes.BLOCK, state), off, chips);
    final Optional<ImpactKind> kind = kind(state);
    if (kind.isEmpty()) {
      hear(state.getSoundGroup().getHitSound().getId(), at);
      return;
    }
    hear(sounds.impact(kind.get()), at);
    switch (kind.get()) {
      case METAL -> {
        hear(sounds.impact(ImpactKind.RICOCHET), at);
        show(
            ParticleTypes.ELECTRIC_SPARK,
            off,
            new Chips(chips.count() * EXTRAS_PER_CHIP, chips.spread(), SPARK_SPEED));
      }
      case DIRT -> show(new BlockStateParticleEffect(ParticleTypes.DUST_PILLAR, state), off, chips);
      default -> {}
    }
  }

  void water(final Vec3d from, final Vec3d to) {
    surface(from, to)
        .ifPresent(
            at -> {
              hear(sounds.impact(ImpactKind.WATER), at);
              show(
                  ParticleTypes.SPLASH,
                  at,
                  new Chips(chips.count() * EXTRAS_PER_CHIP, SPLASH_SPREAD, chips.speed()));
            });
  }

  private Optional<Vec3d> surface(final Vec3d from, final Vec3d to) {
    if (submerged(from)) {
      return Optional.empty();
    }
    return BlockView.raycast(
        from,
        to,
        world,
        (view, pos) -> {
          final FluidState fluid = view.getFluidState(pos);
          final BlockHitResult hit =
              fluid.isIn(FluidTags.WATER) ? fluid.getShape(view, pos).raycast(from, to, pos) : null;
          return hit == null ? null : Optional.of(hit.getPos());
        },
        view -> Optional.empty());
  }

  private boolean submerged(final Vec3d at) {
    final BlockPos pos = BlockPos.ofFloored(at);
    final FluidState fluid = world.getFluidState(pos);
    return fluid.isIn(FluidTags.WATER) && at.y < pos.getY() + fluid.getHeight(world, pos);
  }

  private void hear(final Identifier sound, final Vec3d at) {
    if (heard.add(sound)) {
      GunNoise.at(world, at, sound, SoundCategory.BLOCKS);
    }
  }

  private void show(final ParticleEffect particle, final Vec3d at, final Chips burst) {
    world.spawnParticles(
        particle,
        at.x,
        at.y,
        at.z,
        burst.count(),
        burst.spread(),
        burst.spread(),
        burst.spread(),
        burst.speed());
  }
}
