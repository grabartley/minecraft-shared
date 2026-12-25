package com.grahambartley.shared.guns.state;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.testsupport.MinecraftBootstrapExtension;
import java.util.Optional;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrapExtension.class)
class PerHolderTest {

  private final PerHolder<ArmorStandEntity, Integer> values = new PerHolder<>();

  private static ArmorStandEntity holder() {
    return new ArmorStandEntity(EntityType.ARMOR_STAND, null);
  }

  @Test
  @DisplayName("two entities that are equal by id keep separate values")
  void sameIdIsNotTheSameHolder() {
    final ArmorStandEntity server = holder();
    final ArmorStandEntity client = holder();
    client.setId(server.getId());
    assertEquals(server, client);
    values.put(server, 1);
    values.put(client, 2);
    assertEquals(Optional.of(1), values.get(server));
    assertEquals(Optional.of(2), values.remove(client));
    assertEquals(Optional.of(1), values.get(server));
  }

  @Test
  @DisplayName("a value starts from the first one given and then moves on")
  void update() {
    final ArmorStandEntity holder = holder();
    assertEquals(1, values.update(holder, 0, value -> value + 1));
    assertEquals(2, values.update(holder, 0, value -> value + 1));
  }

  @Test
  @DisplayName("only the values that are kept stay")
  void keepIf() {
    final ArmorStandEntity kept = holder();
    final ArmorStandEntity dropped = holder();
    values.put(kept, 1);
    values.put(dropped, 2);
    values.keepIf((holder, value) -> value == 1);
    assertEquals(Optional.of(1), values.get(kept));
    assertEquals(Optional.empty(), values.get(dropped));
  }

  @Test
  @DisplayName("advancing moves each value on and drops the ones with nothing next")
  void advance() {
    final ArmorStandEntity going = holder();
    final ArmorStandEntity done = holder();
    values.put(going, 1);
    values.put(done, 2);
    values.advance((holder, value) -> value == 1 ? Optional.of(5) : Optional.empty());
    assertEquals(Optional.of(5), values.get(going));
    assertEquals(Optional.empty(), values.get(done));
  }

  @Test
  @DisplayName("a value removed or replaced while it advances is not put back")
  void advanceKeepsChangesMadeMeanwhile() {
    final ArmorStandEntity removed = holder();
    final ArmorStandEntity replaced = holder();
    final ArmorStandEntity restarted = holder();
    values.put(removed, 1);
    values.put(replaced, 2);
    values.put(restarted, 3);
    values.advance(
        (holder, value) -> {
          if (value == 1) {
            values.remove(holder);
          } else {
            values.put(holder, value * 10);
          }
          return value == 3 ? Optional.empty() : Optional.of(5);
        });
    assertEquals(Optional.empty(), values.get(removed));
    assertEquals(Optional.of(20), values.get(replaced));
    assertEquals(Optional.of(30), values.get(restarted));
  }
}
