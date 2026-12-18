package com.grahambartley.shared.gore.migration;

import com.grahambartley.shared.gore.body.Bodies;
import com.grahambartley.shared.gore.body.BodyState;
import com.grahambartley.shared.gore.limb.LimbPenalties;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class BodyAdoption {

  private BodyAdoption() {}

  public static void onLoad(final Entity entity) {
    if (entity instanceof LivingEntity living && !living.getWorld().isClient()) {
      adopt(living, GoreMigration.legacyBodies(), GoreMigration.legacyModifiers());
    }
  }

  static void adopt(
      final LivingEntity entity,
      final List<AttachmentType<BodyState>> bodies,
      final List<Identifier> modifiers) {
    boolean moved = false;
    for (final AttachmentType<BodyState> old : bodies) {
      final BodyState body = entity.removeAttached(old);
      if (body != null) {
        final BodyState kept = kept(entity.getAttached(Bodies.TYPE), body);
        Bodies.keep(entity, kept);
        moved = true;
      }
    }
    if (removeModifiers(entity, modifiers) && !moved) {
      LimbPenalties.apply(entity);
    }
  }

  static BodyState kept(@Nullable final BodyState current, final BodyState old) {
    return current == null ? old : current;
  }

  private static boolean removeModifiers(
      final LivingEntity entity, final List<Identifier> modifiers) {
    if (modifiers.isEmpty()) {
      return false;
    }
    boolean removed = false;
    for (final RegistryEntry<EntityAttribute> attribute :
        Registries.ATTRIBUTE.streamEntries().toList()) {
      final EntityAttributeInstance instance = entity.getAttributeInstance(attribute);
      if (instance != null) {
        for (final Identifier id : modifiers) {
          removed |= instance.removeModifier(id);
        }
      }
    }
    return removed;
  }
}
