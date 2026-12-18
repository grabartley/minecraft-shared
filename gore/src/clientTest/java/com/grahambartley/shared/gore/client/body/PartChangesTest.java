package com.grahambartley.shared.gore.client.body;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.entity.mob.ZombieEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PartChangesTest {

  @Test
  @DisplayName("restore puts back what each part showed before it was first changed")
  void restores() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    zombie.leftArm.visible = false;
    final PartChanges changes = new PartChanges();
    changes.show(zombie.rightArm, false);
    changes.show(zombie.rightArm, true);
    changes.show(zombie.rightArm, false);
    changes.show(zombie.leftArm, true);
    changes.show(zombie.head, true);
    assertFalse(zombie.rightArm.visible);
    assertTrue(zombie.leftArm.visible);
    changes.restore();
    assertTrue(zombie.rightArm.visible);
    assertFalse(zombie.leftArm.visible);
    assertTrue(zombie.head.visible);
  }

  @Test
  @DisplayName("restore forgets the changes, so a later restore leaves new values alone")
  void forgets() {
    final ZombieEntityModel<ZombieEntity> zombie = TestModels.zombie();
    final PartChanges changes = new PartChanges();
    changes.show(zombie.rightArm, false);
    changes.restore();
    zombie.rightArm.visible = false;
    changes.restore();
    assertFalse(zombie.rightArm.visible);
  }
}
