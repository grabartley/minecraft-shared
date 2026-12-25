package com.grahambartley.shared.guns.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.guns.TestItems;
import com.grahambartley.shared.guns.api.GunShooting;
import com.grahambartley.shared.guns.item.GunHolds;
import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.lang.reflect.Field;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrapExtension.class)
class GunInputTest {

  private final KeyBinding use = mock(KeyBinding.class);

  private static MinecraftClient client(final ClientPlayerEntity player, final KeyBinding use) {
    final GameOptions options = mock(GameOptions.class);
    set(options, "useKey", use);
    final MinecraftClient client = mock(MinecraftClient.class);
    set(client, "options", options);
    client.player = player;
    return client;
  }

  private static void set(final Object owner, final String name, final Object value) {
    try {
      final Field field = owner.getClass().getField(name);
      field.setAccessible(true);
      field.set(owner, value);
    } catch (final ReflectiveOperationException missing) {
      throw new AssertionError(missing);
    }
  }

  private static ClientPlayerEntity player() {
    final ClientPlayerEntity player = mock(ClientPlayerEntity.class);
    when(player.getMainHandStack()).thenReturn(ItemStack.EMPTY);
    when(player.getOffHandStack()).thenReturn(ItemStack.EMPTY);
    return player;
  }

  private static LivingEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("a press that has cleaned nothing can be used")
  void unused() {
    assertFalse(GunInput.spent(false, true, false));
  }

  @Test
  @DisplayName("a press that cleaned a gun is spent until the key is let go")
  void spentUntilLetGo() {
    boolean spent = GunInput.spent(false, true, true);
    spent = GunInput.spent(spent, true, false);
    assertTrue(spent);
    spent = GunInput.spent(spent, false, false);
    assertFalse(spent);
    spent = GunInput.spent(spent, true, false);
    assertFalse(spent);
  }

  @Test
  @DisplayName("letting go part way through a cleaning frees the next press")
  void letGoEarly() {
    assertFalse(GunInput.spent(GunInput.spent(false, true, true), false, true));
  }

  @Test
  @DisplayName("using a gun never plays the item swap movement")
  void gun() {
    assertFalse(GunInput.playsSwap(holder(), new ItemStack(TestItems.PISTOL)));
  }

  @Test
  @DisplayName("any other item plays it as the game does")
  void otherItem() {
    assertTrue(GunInput.playsSwap(holder(), new ItemStack(Items.IRON_NUGGET)));
    assertTrue(GunInput.playsSwap(holder(), ItemStack.EMPTY));
  }

  @Test
  @DisplayName("a tool that cleans a gun does not play it until the cleaning ends")
  void cleaning() {
    final LivingEntity holder = holder();
    final ItemStack tool = new ItemStack(Items.IRON_NUGGET);
    GunHolds.hold(holder, GunHolds.Hold.CLEAN);
    assertFalse(GunInput.playsSwap(holder, tool));
    GunHolds.release(holder);
    assertTrue(GunInput.playsSwap(holder, tool));
  }

  @AfterEach
  void forget() {
    GunInput.reset();
  }

  @ParameterizedTest(name = "{0} used, loaded {1}: holds {2}")
  @CsvSource({"OFF_HAND, true, true", "OFF_HAND, false, false", "MAIN_HAND, true, false"})
  @DisplayName("use on a loaded gun in the off hand holds the sprint, fired or not")
  void usedHolds(final Hand hand, final boolean loaded, final boolean holds) {
    final ClientPlayerEntity player = player();
    final MinecraftClient client = client(player, use);
    try (MockedStatic<GunShooting> shooting = mockStatic(GunShooting.class)) {
      shooting.when(() -> GunShooting.loaded(player, hand)).thenReturn(loaded);
      GunInput.used(player, hand);
      assertEquals(holds, GunInput.holdsSprint(client));
    }
  }

  @ParameterizedTest(name = "use held {0}, still loaded {1}: holds {2}")
  @CsvSource({"true, true, true", "false, true, false", "true, false, false"})
  @DisplayName("the hold lasts while use is held and the gun has a shot left")
  void holdLasts(final boolean held, final boolean loaded, final boolean holds) {
    final ClientPlayerEntity player = player();
    final MinecraftClient client = client(player, use);
    when(use.isPressed()).thenReturn(held);
    try (MockedStatic<GunShooting> shooting = mockStatic(GunShooting.class)) {
      shooting.when(() -> GunShooting.loaded(player, Hand.OFF_HAND)).thenReturn(true, loaded);
      GunInput.used(player, Hand.OFF_HAND);
      GunInput.tick(client);
      assertEquals(holds, GunInput.holdsSprint(client));
    }
  }

  @Test
  @DisplayName("each try of held use holds the sprint only if it reaches the off hand gun")
  void eachTry() {
    final ClientPlayerEntity player = player();
    final MinecraftClient client = client(player, use);
    try (MockedStatic<GunShooting> shooting = mockStatic(GunShooting.class)) {
      shooting.when(() -> GunShooting.loaded(player, Hand.OFF_HAND)).thenReturn(true);
      GunInput.used(player, Hand.OFF_HAND);
      assertFalse(GunInput.heldUse(client));
      assertFalse(GunInput.holdsSprint(client));
      GunInput.used(player, Hand.OFF_HAND);
      assertTrue(GunInput.holdsSprint(client));
    }
  }
}
