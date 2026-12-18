# Nightborn Saved Data That Gore And Guns Would Rename

Checked on 2026-12-18 against Nightborn `main` at `1096d3a0` and its public releases. Nightborn has public pre-releases (v0.3.0, v0.4.0 and v0.5.0), so players already have worlds with this data.

## Answer

Yes, a save migration is needed for both modules. Nightborn worlds store limb state since v0.4.0 and gun state since v0.5.0, all under the `nightborn` namespace. If the `gore` and `guns` modules store the same data under their own mod ids, old worlds lose it or, for limb penalties, keep a penalty that can never be cleared.

## Saved Keys The Gore Module Would Rename

All in Nightborn's `dismember` package, shipped since v0.4.0.

| Key | Kind | Where | What it holds |
| --- | --- | --- | --- |
| `nightborn:body` | Entity attachment, persistent and synced | [Dismemberment.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/dismember/Dismemberment.java) | `BodyState`: `parts`, `last_cut_at` and `gash` |
| `nightborn:lost_limb_speed` | Persistent attribute modifier | [LimbPenalties.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/dismember/LimbPenalties.java) | Movement speed penalty |
| `nightborn:lost_limb_jump` | Persistent attribute modifier | Same | Jump strength penalty |
| `nightborn:lost_limb_attack_speed` | Persistent attribute modifier | Same | Attack speed penalty |
| `nightborn:lost_limb_reach` | Persistent attribute modifier | Same | Reach penalty |
| `nightborn:lost_limb_step` | Persistent attribute modifier | Same | Step height penalty |

Inside `nightborn:body`:

- `parts` maps a body part name to a lost part with `condition`, `lost_at`, `bleed_ticks` and an optional `regrow` (`left` and `total`).
- `gash` holds `opened_at` and `ticks`. It was added in v0.5.0, so a body saved by v0.4.0 has no `gash`.
- `regrow` is vampire-only data, and regrowth stays in Nightborn. The gore module's body data must still carry it, or the migration must move it into a Nightborn-owned attachment. Otherwise a vampire in an old world loses its regrowth progress.

The bleeding the gore issue asks for lives here, in `bleed_ticks` and `gash`. Nightborn's `blood` package is vampire blood (feeding, starving and blood gifts), not bleeding, and has nothing the gore module needs. There is no `wound` package. Wound code such as `WoundSearing` is in `dismember`.

## Saved Keys The Guns Module Would Rename

All in Nightborn's `gun` package, shipped since v0.5.0.

| Key | Kind | Where | What it holds |
| --- | --- | --- | --- |
| `nightborn:gun` | Item data component | [GunComponents.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/gun/GunComponents.java) | `GunState`: `powder`, `round`, `steps`, `fouling` and `sparks` |
| `nightborn:wheellock_pistol`, `nightborn:musketoon` | Item ids | [GunItems.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/gun/GunItems.java) | The guns, carrying `nightborn:gun` |
| `nightborn:iron_ball`, `nightborn:silver_ball`, `nightborn:iron_shot`, `nightborn:silver_shot` | Item ids | Same | Ammo |
| `nightborn:gunlock`, `nightborn:pistol_barrel`, `nightborn:musketoon_barrel`, `nightborn:musketoon_pattern`, `nightborn:cleaning_kit` | Item ids | Same | Parts and tools |
| `nightborn:ball`, `nightborn:shot` | Entity types | [GunEntities.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/gun/GunEntities.java) | Shots in flight, with an `Origin` tag |
| `nightborn:muzzle_flash` | Block | [GunBlocks.java](https://github.com/grabartley/minecraft-nightborn/blob/v0.5.0/src/main/java/com/grahambartley/nightborn/gun/GunBlocks.java) | A short-lived light that removes itself |

Shots in flight and the muzzle flash last a moment, so losing them in an old world does no harm. The items and the `nightborn:gun` component matter.

## Saved Data That Stays In Nightborn

These were checked and are not part of either move:

- `nightborn:hand_shot`, in the `gear` package. It is for bows and crossbows, not guns.
- The `ammo` package's crossbow bolts, garlic bombs and `nightborn:garlic_fumes` effect. The guns issue keeps these in Nightborn.
- Every attachment in the `blood` package (`nightborn:blood`, `nightborn:blood_capacity`, `nightborn:blood_gift` and `nightborn:starving`).
- The dynamic registries under `data/nightborn/nightborn/` (`body_zones`, `limb_costs`, `body_rule`, `regrow_stages` and `silver_limb`). These are data pack files, not world saves. They move by copying the files into the module's data format.

## Settings That Would Move

These are not world data, but players and server owners have set them, and moving them must keep their values. Whichever module ends up owning each setting reads Nightborn's old value once, the first time it finds no value of its own.

- The client's gore setting (Full, Reduced or Off), saved under the key `gore` in `config/nightborn/client-state.json`.
- The `dismemberment` section of each world's `nightborn/server-config.json`, from `config/DismembermentSettings.java`, shipped since v0.4.0. It holds whether dismemberment is on, the sever chance, the bleed times and the headless settings.
- The gun settings in the `gear` section of the same file, from `config/GunSettings.java` and `config/MusketoonSettings.java`, shipped since v0.5.0. They hold damage, reload times, fouling and misfire values. They share the section with other gear settings, so only the gun keys move.

## What Happens To A Renamed Key

Read from the source of Fabric API 0.116.12 and Minecraft 1.21.1 with Yarn `1.21.1+build.3`.

- **Attachment.** An unknown attachment id is skipped with a warning when the entity loads, and is gone at the next save. See Fabric API's [AttachmentSerializingImpl.java L66-L78](https://github.com/FabricMC/fabric/blob/0.116.12%2B1.21.1/fabric-data-attachment-api-v1/src/main/java/net/fabricmc/fabric/impl/attachment/AttachmentSerializingImpl.java#L66-L78). So once nothing registers `nightborn:body`, lost limbs grow back for free.
- **Persistent attribute modifier.** `EntityAttributeInstance.readNbt` loads every saved modifier, whatever its id, and nothing removes it unless code asks for that id. If the gore module applies its own `lost_limb_*` modifiers under a new id, the old `nightborn:` ones stay forever. The player is slowed twice, and regrowing the limb never lifts the old penalty.
- **Item data component.** `ComponentChanges.Type.CODEC` fails on an unknown component id, and the codec library keeps the rest of the stack as a partial result (`DispatchedMapCodec` in DataFixerUpper 8.0.16). `ItemStack.fromNbt` accepts the partial result and logs "Tried to load invalid item". So the gun stays but loses its powder, chambered round and fouling. This was read from source, not tried in a game.
- **Item id.** An item whose id is not registered fails to load and the stack is lost.
- **Entity type.** An entity whose type is not registered is dropped when its chunk loads (`EntityType.getEntityFromNbt` logs "Skipping Entity").

## The Migration Needed

1. **Keep Nightborn's item ids.** Nightborn's guns and ammo keep their `nightborn:` item ids when Nightborn moves onto the guns module. The module provides the item behaviour and data format, and each mod registers its own items under its own namespace. Changing these ids would delete the items from players' inventories and chests, and no migration can bring them back once Nightborn stops registering them.
2. **Let the module adopt old keys.** Each module offers a way for a mod to name its old keys when it moves onto the module. The module then registers those old keys with the same codecs, so the old data still loads, and moves it into the module's own keys:
	- `gore`: the old `nightborn:body` attachment stays registered for good, since entities in chunks nobody has visited load much later. On entity load, copy `nightborn:body` into the module's body attachment and remove the old one. Remove the five `nightborn:lost_limb_*` modifiers, and let the module apply its own from the body state.
	- `guns`: the old `nightborn:gun` component stays registered for good. Stacks in chests, shulker boxes, item frames, mob equipment and chunks nobody has visited never tick, so they only decode if the old id is still known. When a stack is used or ticked in an inventory, its data is copied into the module's gun component and the old component is removed. The gun code reads either component, so an unmoved stack still works.
3. **Keep vampire data.** The gore migration keeps each lost part's `regrow` data, either in the module's body data or in a Nightborn attachment.
4. **Prove it.** Gametests load a body saved in Nightborn's v0.4.0 format (no `gash`) and in its v0.5.0 format, and a gun stack saved in its v0.5.0 format. They check that the state comes through and the old keys are gone.

Items keep their old ids because each mod owns its own items. A body or a gun component is different: when two mods use the gore module, both act on the same body of the same entity, so that state has to live under one key the module owns.

The modules hold the mechanism. Nightborn names the old keys in its own switch-over change, so no `nightborn` id is written into this repo's modules.
