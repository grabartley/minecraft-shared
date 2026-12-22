package com.grahambartley.shared.gore.sever;

import com.grahambartley.shared.gore.Gore;
import com.grahambartley.shared.gore.api.Blow;
import com.grahambartley.shared.gore.api.Cutting;
import com.grahambartley.shared.gore.api.GoreEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;

public final class BlowReading {

  public static final TagKey<Item> SEVERING_WEAPONS =
      TagKey.of(RegistryKeys.ITEM, Gore.id("severing_weapons"));
  public static final TagKey<DamageType> SEVERING =
      TagKey.of(RegistryKeys.DAMAGE_TYPE, Gore.id("severing"));
  public static final TagKey<DamageType> NEVER_SEVERS =
      TagKey.of(RegistryKeys.DAMAGE_TYPE, Gore.id("never_severs"));
  public static final TagKey<DamageType> WEAPON_BLOWS =
      TagKey.of(RegistryKeys.DAMAGE_TYPE, Gore.id("weapon_blows"));
  public static final TagKey<EntityType<?>> NEVER_SEVERING_SHOTS =
      TagKey.of(RegistryKeys.ENTITY_TYPE, Gore.id("never_severing_shots"));
  public static final TagKey<EntityType<?>> SHOTS =
      TagKey.of(RegistryKeys.ENTITY_TYPE, Gore.id("shots"));

  private BlowReading() {}

  public static Blow read(final DamageSource source, final LivingEntity victim) {
    final Cutting cutting = BodyRuleData.cutting(source.getAttacker());
    final Entity direct = source.getSource();
    final boolean marked = source.isIn(SEVERING);
    final boolean melee = meleeBlow(source);
    return GoreEvents.BLOW
        .invoker()
        .read(
            victim,
            source,
            new Blow(
                cutting.severing(marked, melee && edged(source.getWeaponStack()), melee),
                barred(
                    cutting,
                    marked,
                    source.isIn(NEVER_SEVERS),
                    direct != null && direct.getType().isIn(NEVER_SEVERING_SHOTS),
                    source.isDirect()
                        && direct instanceof PlayerEntity player
                        && player.getMainHandStack().isEmpty(),
                    source.getAttacker() != null,
                    blast(source)),
                direct != null && direct.getType().isIn(SHOTS)));
  }

  public static boolean meleeBlow(final DamageSource source) {
    return source.isDirect() && source.isIn(WEAPON_BLOWS);
  }

  public static boolean blast(final DamageSource source) {
    return source.isIn(DamageTypeTags.IS_EXPLOSION);
  }

  private static boolean edged(final ItemStack weapon) {
    return weapon != null && weapon.isIn(SEVERING_WEAPONS);
  }

  static boolean barred(
      final Cutting cutting,
      final boolean marked,
      final boolean neverSevers,
      final boolean neverSeveringShot,
      final boolean fist,
      final boolean struck,
      final boolean blast) {
    return cutting.bars(marked) || neverSevers || neverSeveringShot || fist || !(struck || blast);
  }
}
