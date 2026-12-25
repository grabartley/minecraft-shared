package com.grahambartley.shared.guns.fire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.api.GunStats;
import com.grahambartley.shared.guns.data.GunEffects;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrapExtension.class)
class SubduingTest {

  private static final List<LivingEntity> SUBDUED = new ArrayList<>();

  @BeforeAll
  static void listen() {
    GunEvents.SUBDUED.register((target, source) -> SUBDUED.add(target));
  }

  @BeforeEach
  void start() {
    SUBDUED.clear();
  }

  private static DamageSource from(final Entity projectile) {
    final DamageSource source = mock(DamageSource.class);
    when(source.getSource()).thenReturn(projectile);
    return source;
  }

  private static BulletEntity bullet(final boolean nonLethal) {
    final BulletEntity bullet = mock(BulletEntity.class);
    when(bullet.flight())
        .thenReturn(
            Flight.of(
                GunStats.DEFAULTS,
                new GunEffects(
                    nonLethal,
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty())));
    return bullet;
  }

  @ParameterizedTest
  @ValueSource(classes = {LivingEntity.class, PlayerEntity.class})
  @DisplayName("a non-lethal round leaves a mob or a player at 1 health and says so")
  void subdues(final Class<? extends LivingEntity> kind) {
    final LivingEntity target = mock(kind);
    assertEquals(false, Subduing.allowDeath(target, from(bullet(true)), 20.0F));
    verify(target).setHealth(1.0F);
    assertEquals(List.of(target), SUBDUED);
  }

  @Test
  @DisplayName("a plain round and any other damage still kill")
  void kills() {
    final LivingEntity target = mock(LivingEntity.class);
    assertEquals(true, Subduing.allowDeath(target, from(bullet(false)), 20.0F));
    assertEquals(true, Subduing.allowDeath(target, from(null), 20.0F));
    verify(target, never()).setHealth(anyFloat());
    assertEquals(List.of(), SUBDUED);
  }
}
