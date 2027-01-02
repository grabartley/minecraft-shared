# Guns

The `guns` module (mod id `gb_guns`) runs every gun in our mods. A mod registers its own gun, round and gun mod items under its own namespace, and describes each gun in a data file. The module does the rest: firing, falloff, spread, recoil, reloading, the ammo counter, wear, jams, cleaning, gun mods, and the flash, casings, sounds and shake of each shot.

The test server's fixtures are worked examples. They reproduce Nightborn's wheellock pistol and musketoon and HeistCraft's service pistol, submachine gun and revolver, with HeistCraft's extended and drum magazines, suppressor and armour piercing rounds, and add a rubber round, a tracer round, a flash hider, a flashlight, a laser sight, an outline scope, a bayonet, a long barrel, a gold finish and a pump shotgun, in `test-server/src/main/resources/data/gb_test_server/`. The service pistol and submachine gun leave a wisp of smoke, and the others a puff.

Everything a mod may use from its code is in `com.grahambartley.shared.guns.api` and `com.grahambartley.shared.guns.client.api`. The other packages are the module's own and can change in any release.

## Adding Guns To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Register the mod's gun, round and gun mod items under its own namespace, as [Items](#items) says.
3. Add a data file for each gun in `data/<namespace>/guns/`, and add each gun item to `c:tools/guns`, so other mods can tell it is a gun.
4. Nest the [`controls`](controls.md), [`config`](config.md), [`animation`](animation.md) and [`datafiles`](datafiles.md) modules too, at the same version, and depend on GeckoLib, which `animation` needs. Guns registers its keys through `controls`, keeps the player's aim and camera shake settings in `config`, plays its clips through `animation` and reads its data files through `datafiles`.
5. Set `key_reloads` to 0 on any gun that should only reload by holding use. The module registers the [reload key](#reloading) itself, so a mod registers no key of its own.
6. Add any [hooks](#hooks) the mod needs, such as `GunHolder` on mobs that carry guns.
7. The module ships its own lines in 7 languages. A mod rewords any of them by adding the same keys to its own `assets/gb_guns/lang/` files.

## Items

- A gun is a `GunItem` built with the id of its data file, for example `new GunItem(Identifier.of("nightborn", "wheellock_pistol"), settings)`. Give it a durability: each shot costs one point.
- Rounds, charges and gun mods are plain items, matched by id or tag. There are no magazine items: a gun holds its own rounds, up to its `capacity`.
- Any item in `c:ammo_carriers` that holds items as a bundle or a container is searched for rounds and charges before the inventory.
- Any item in `c:tools/gun_cleaning` cleans the gun in the other hand while use is held. Once it is clean, use does nothing more until the player lets go of the key, so the gun does not fire by itself. A damageable tool loses one point a cleaning.

The module also defines the tags `c:ammunition`, `c:ammunition/silver` and `c:tools/guns`, for mods to fill and read. It also defines the block tags `gb_guns:penetrable`, the blocks a shot can pass through, and `gb_guns:impact/<kind>`, which [Impacts](#impacts) covers.

## Controls

With a gun in the main hand, attack fires it and use aims down the sights. Neither breaks blocks, hits creatures or uses blocks such as doors, so a missed shot never mines the wall. Players open doors, press buttons and talk to villagers with the interact key, O by default, which uses the block or creature as an empty main hand would and leaves the gun where it is. The server checks the use as vanilla does, so the key cannot reach further or get past spawn protection. Like vanilla, the client shows the use at once and the server confirms it, so a refused door never stays open on screen. When the key finds nothing, or what it finds has no use, it switches the [gun light](#effects) in the player's hands on or off. With no gun light fitted, the module calls the `IDLE_INTERACT` hook. A use the server refuses calls nothing, though on a block the player may not touch, such as one under spawn protection, the key still switches the light. With a gun only in the off hand, vanilla use works as normal and the key only switches that gun's light, if it has one.

- Aiming brings the sights up over `aim_ticks`, zooming the view to `zoom` and moving the spread from `hip_spread` to `aimed_spread` as it goes. Lowering takes as long. A player cannot sprint while aiming, and moves at `aimed_speed`. The crosshair shows the current spread and hides while aiming.
- Each player picks hold or toggle aiming with the `aimToggle` setting, in the config screen or with `/gunsclient`. Hold aims while use is held. Toggle aims on one press and lowers on the next. The setting is kept with the player's other [settings](#settings).
- A semi automatic gun fires once a press. A held trigger fires an automatic gun every fire interval, and a burst gun fires its whole burst from one press.
- Pulling the trigger on an empty gun clicks. Pulling it again starts a reload, as the [reload key](#reloading) would. A gun with `key_reloads` at 0 only clicks, and reloads by holding use.
- While the gun is jammed, blocked by a full other hand, or empty with something to reload, use clears the jam, reloads or clicks as before, in place of aiming. `trigger_controls` changes how a jam is cleared.
- With a one-handed gun in each hand, there is no aiming. Attack fires the main hand gun and use fires the other. Use cannot clear a jam in the main hand gun then, so the player puts the other gun away first, unless the gun's `trigger_controls` is `press`.
- A gun with `trigger_controls` set to `press` clears a jam with one press, with nothing held. Attack clicks and starts clearing the main hand gun, and use does the same for the gun in the other hand. The clear takes `clear_ticks`, and pressing again does not start it over or speed it up. Switching item, dying or dropping the gun stops it and leaves the gun jammed. Each hand clears on its own, so both can clear at once. With one gun, in the main hand, use aims even while it is jammed.
- A held use counts as one press, so an automatic gun that jams while use is held is not cleared until the player lets go and presses again. Attack clears a jam even while the gun is cooling down or the other hand is full. Use on the gun in the other hand does nothing until the cooldown is over.
- With `press`, the first use on an empty gun in the other hand clicks and the second starts the reload, as attack does for the main hand. If its `key_reloads` is 0, the second use reloads it for as long as use is held.
- A gun drawn from the hotbar or swapped into a hand cannot fire for `draw_ticks`. While sprinting, and for `sprint_to_fire_ticks` after, the gun is lowered and cannot fire or aim. The gun plays its `sprint` [clip](#clips) until then, and takes 3 ticks to come back up. It rises over the last 3 of `sprint_to_fire_ticks`, so it is up for the first shot. With fewer than 3 it starts to rise as the sprint ends and can fire before it is all the way up. Pulling the trigger in that time fires the gun as soon as it is ready, unless the player starts sprinting again first. Pressing attack stops a sprint so the gun can come up, and so does use on a loaded gun in the other hand: hold it until that gun fires. While use is held and that gun is loaded, the sprint key cannot start another sprint.
- Each hip shot adds `bloom` to the spread, up to the moving spread. Aiming holds bloom back by how far the sights are up. Bloom fades by `bloom_recovery` degrees a second.
- Each shot kicks the view sideways by up to `side_recoil` of the upward kick, either way, and both kicks settle back. Sneaking scales the kick by `sneak_recoil`.
- Aimed through a scope with a zoom of 4 or more, the view sways in a slow figure of eight by `sway` degrees. Holding the sprint key holds the breath, since an aiming player cannot sprint, and stops the sway for up to `breath_ticks`. After that, after letting go, or after leaving the scope, the breath cannot be held again for `breath_recovery_ticks`.
- The inspect key, I by default, plays the `inspect` cue. The bash key, Y by default, strikes with the gun in the main hand for its `bash_damage`, with the usual knockback of a hit, once a second. It plays the `bash` cue.
- Mobs that fire guns always count as fully aimed.

The first time a player holds a gun in the main hand in a world, the action bar shows the controls in two parts, 3 seconds apart: fire, aim and reload, then interact, inspect and bash. It names the player's own keys and is shown once per player. `GunKeyNames` holds the id of each key, for a mod's own guide or hints. A gun with `key_reloads` at 0 shows holding use as its reload.

## Reloading

The reload key, R by default, reloads any held gun that is not full. It is registered through [`controls`](controls.md) with the conditions `inWorld()` and `holdingItem(GunItem.class)`. With a gun held, reload gets the key over a binding on the same key that only needs the world, such as Nightborn's first power, and without a gun that binding gets it. Holding use with an empty gun reloads it too.

A mod whose own key should win over reload when there is nothing to reload adds `GunConditions.nothingToReload()` to that key, as in [A Second Situation](controls.md#a-second-situation). It holds while the player holds a gun and every gun in their hands is full or only reloads by holding use.

- A reload takes rounds of the type the gun last held first, then any other type that fits. The last round loaded is the first one fired.
- A gun reloaded with a round still chambered keeps it, so a pistol with a `capacity` of 12 can hold 13. A gun with no `chamber` step, such as a revolver, counts its chamber in its capacity.
- A muzzle loaded gun starts a reload only with a round to load, or to ram one that is already seated.
- With a gun in each hand, one press reloads the main hand gun and then the other.
- Firing a gun that is ready breaks off its reload, and so does attacking with the other hand or taking the gun out of the hand. Sprinting breaks off a reload started with the key, while holding use to reload stops the sprint instead. The gun keeps the steps already done, so the next reload carries on from where it stopped.
- Pressing the key when nothing can be reloaded clicks. Pressing it again during a reload does nothing, and neither does holding use, so a reload always takes its full time.
- Right clicking rounds onto a gun in an inventory loads as many as fit at once, and clicks when the gun is full. Gunpowder fills a gun with a charge the same way.

### The Ammo Counter

While a gun is held, a small counter beside the hotbar shows the rounds loaded, the capacity, how many rounds the player carries and their ammo type, ammo carriers included. Under the rounds is a bar with a segment for each round, or for every few rounds in a big magazine. During a reload the bar fills until the reload is done. The counter fades back after 3 seconds with no change, and comes forward again when the gun fires, reloads or is swapped, or the rounds carried change. At a quarter of the capacity or less it turns red, says so in words and stays bright.

When the gun is empty it shows the reload key, or holding use for a gun with `key_reloads` at 0. With two guns held, use works only one of them: the off-hand gun when both are one-handed, or the main hand gun when either is two-handed. Such a gun in the hand that use does not work only says it is empty. Put the other gun away to reload it. With a gun in each hand, each gun has its own counter, on the side of the hand that holds it.

When a `MAY_HANDLE` listener refuses `RELOAD`, an empty gun only says it is empty, with no key.

The ammo's name follows the number carried, as in "1 Pistol round" and "40 Pistol rounds". Give each ammo item a plural in the mod's language files by adding `.other` to its name key. Languages with more plural forms, such as Russian, can also add `.few` and `.many`. An item with no plural in the player's language always shows its name as it is.

```json
{
"item.my_mod.pistol_round": "Pistol round",
"item.my_mod.pistol_round.other": "Pistol rounds"
}
```

While the counter is on the right, the game's subtitles sit above it. A mod that draws something of its own there can do the same: `GunHud.counterHeightOnRight()` says how many pixels the counter takes from the bottom of the screen at the right of the hotbar, and is 0 while none is drawn there. The [power bar](skills.md#clear-of-other-huds) takes it as it is.

### Fitting Gun Mods

Players fit a gun mod by clicking it onto a gun in any inventory. A slot that is taken swaps, and the old mod goes to the cursor. When the new mod leaves the gun with less room, the rounds that no longer fit go back to the player. A gun mod that does not fit is refused with a sound and a line that names the guns it fits.

`FittedMods` does the same from code, such as a mod's own bench screen. Call `fit` and `takeOff` on the server:

| Method | What it does |
| --- | --- |
| `list(gun)` | The fitted gun mods by slot name. The stacks are copies |
| `fit(player, gun, mod)` | Fits one of the stack and returns the gun mod it replaced, or an empty stack when the slot was free. Returns nothing when it does not fit. The caller takes the item from the player |
| `slotFor(world, gun, mod)` | The slot the gun mod would go in, or nothing when it does not fit |
| `takeOff(player, gun, slot)` | Takes the gun mod off and returns it, or an empty stack when the slot is free. Rounds that no longer fit go to the player |

## Data Files

Data packs hold three kinds of file. Each is read from `data/<namespace>/<folder>/<name>.json` and known by `<namespace>:<name>`.

| Folder | What it describes |
| --- | --- |
| `guns` | One gun |
| `gun_ammo` | How a round changes the gun that fires it, and its effects |
| `gun_mods` | A mod, the slot it fits, how it changes the gun, and its effects |

An item field takes an item id, or a tag id starting with `#`.

### Guns

| Field | Default | Meaning |
| --- | --- | --- |
| `hands` | `one` | `one` or `two`. A two-handed gun will not fire while the other hand holds anything |
| `action` | `semi` | `semi`, `automatic`, `burst`, `pump` or `bolt`. A held trigger fires an automatic gun every fire interval. A burst gun fires `burst_shots` shots `burst_gap` ticks apart. The others fire once a press, and the fire interval sets how fast a pump or bolt is worked |
| `trigger_controls` | `hold` | `hold` or `press`. `hold` clears a jam while use is held. `press` clears it with one press of attack, or of use for a gun in the other hand, as [Controls](#controls) says |
| `feed` | none | `muzzle`, `magazine` or `by_hand` |
| `ammo` | none | The rounds the gun fires |
| `charge` | none | What fills the charge, such as gunpowder. A gun with a charge spends it as its reload steps say |
| `water` | `none` | `none`, `lose_round` (going under water washes out the chambered round) or `jam` (the next shot jams, unless `failures` is 0) |
| `failure` | `misfire` | What a worn gun does when it fails: `misfire` (the round stays, the shot does not go) or `jam` |
| `speedloader` | none | An item that, when carried, loads every empty chamber of a `by_hand` gun in one step taking `speedloader_reload_ticks`. The speedloader is kept |
| `reload_steps` | none | The steps of a reload, in order |
| `sounds` | none | Sound ids for `shot`, `far_shot`, `suppressed_shot`, `click`, `misfire`, `jam`, `unjam`, `cycle`, `charge`, `clean` and `interrupt`. Players far from a shot hear `far_shot` blended in by distance. A suppressed gun plays `suppressed_shot` and no far sound. The same block holds the [feel sounds](#feel-sounds), which have defaults |
| `flash_texture` | the module's own | The picture of the muzzle flash, as a full path such as `my_mod:textures/effect/flash.png` |
| `barrel` | none | Where the barrel ends on the gun's model, as `[x, y, z]` in model pixels, 16 to a block. The flash, the wisp of smoke and a laser's beam start there in first and third person. They start on the model drawn in the hand, even when a mod draws a different one there than in the inventory. They move with a fitted mod that [moves the muzzle](#drawing-gun-mods), if the drawn model shows fitted mods. Without it they start where the muzzle usually is, ahead of the hand, and in the holder's own view that point moves to the middle of the screen and up as they aim |
| `casing` | none | The item drawn as this gun's spent [casing](#casings). A gun with none throws nothing out |
| `effects` | none | What the gun does besides its stats, before its round and mods add theirs, as [Effects](#effects) says |
| `clips` | the module's own | The clip for each thing a player does with the gun, as [Clips](#clips) says |
| `stats` | defaults | The gun's numbers, by the stat names below |
| `crowded` | none | Stat changes while the other hand holds anything |
| `mod_slots` | none | Each slot name and the mod items that fit it |
| `repair` | none | The item that mends the gun in an anvil, such as `minecraft:iron_ingot`. Two of the same gun always combine |

Each reload step has a `name`, an `action`, an optional `sound` and `fouled_sound`, an optional [`clip`](#clips), and `only_when_chamber_empty`, which skips the step when a round is already chambered.

| Step action | What it does |
| --- | --- |
| `none` | Takes time only, for a step such as ramming or dropping a magazine |
| `spend_charge` | Spends one shot of the charge |
| `seat_round` | Takes one round from the holder and chambers it |
| `swap_magazine` | Fills the gun to its `capacity` from the carried rounds |
| `chamber` | Chambers the next round the gun holds |
| `insert_round` | Puts one round in the tube, and repeats while there is room and rounds are carried. A gun with no `chamber` step, such as a revolver, loads its chamber first. When nothing fits, the step passes on to the next one |

A gun with a charge and an empty charge first runs a charge step. The reload time is split evenly between the steps that apply, in whole ticks, as Nightborn's guns do. [Reloading](#reloading) says what stops a reload.

### Clips

The module has a clip for everything a player does with a gun, in first and third person, so a gun needs no clips of its own. It starts and stops them, shows them to everyone nearby, and mirrors them for a left handed player and for a gun in the off hand. Guns that are `one` handed and `two` handed have a set each.

| Clip | Plays |
| --- | --- |
| `hip_idle`, `aimed_idle` | While the gun is held, with the sights down and up |
| `empty_hip_idle`, `empty_aimed_idle` | In place of those two while no round is chambered |
| `steady` | While the breath is held in a scope |
| `hip_walk`, `aimed_walk` | While walking |
| `sprint` | While the gun is lowered for a sprint |
| `draw` | When the gun is drawn, over `draw_ticks`, or at its own length when that is 0 |
| `aim_in`, `aim_out` | As the sights come up and go down, over the time that takes. A gun that aims at once skips them |
| `hip_fire`, `aimed_fire` | On each shot |
| `partial_reload`, `empty_reload` | Over a whole reload, with and without a round chambered |
| `load_round` | Over each reload step of a gun that is not fed by a `magazine`, in place of a reload clip, as below |
| `dry_click`, `jam` | When the trigger clicks and when a shot jams |
| `clear`, `clean` | Over the time it takes to clear a jam or clean the gun |
| `inspect`, `bash` | On those keys |

To change a clip for one gun, name it in the gun's `clips`. The rest stay as they are. A clip is a file in the mod's assets, as [Clip Files](animation.md#clip-files) says:

```json
"clips": {
	"hip_idle": "my_mod:pistol#hip_idle",
	"hip_fire": "my_mod:pistol#hip_fire"
}
```

To change a clip for every gun that does not name its own, put a file in a resource pack in place of the module's. The one-handed set is `assets/gb_guns/animations/one_handed.animation.json` and the two-handed set is `two_handed.animation.json` beside it. A pack's file replaces the whole set, so start from a copy of the module's.

In first person the built-in aimed clips move the gun 8 pixels to the middle of the screen and 1 pixel up from where its model's `firstperson_righthand` display puts it. Set the display so that the sights meet the crosshair after that move.

A `magazine` gun plays `partial_reload` or `empty_reload` over the whole reload. A gun with any other `feed` plays a clip over each step: its `clear` clip for a `chamber` step and its `load_round` clip for the rest, the charge included. If the gun names the clip for the reload it starts, `partial_reload` with a round chambered or `empty_reload` without, that plays over the whole reload instead. With either, a step that names a `clip` of its own plays that. A reload clip it cuts short does not start again, and one does not start at all when the first step names a `clip`, so name one for every step that comes after.

Using a gun never plays the game's item swap movement, in either hand, so it cannot cut across a clip. Putting the gun away, or stopping a reload, a clear or a cleaning, blends its clip out. A dry click, an inspection or a bash does not cut into any of those: the clip that is playing carries on. A bash then swings the arm as the game does, so the blow still shows.

`GunChannels` names the channel each clip plays on, for each hand, so a mod can ask `PlayerClips.playing` what a gun is doing. To play a clip over a gun's, use a channel of your own with a higher priority. A clip started on one of these channels replaces the gun's, and the gun's next clip there replaces yours:

| Channel | Priority | Clips |
| --- | --- | --- |
| `pose(hand)` | 0 | The idle, walking, steady and sprinting clips |
| `move(hand)` | 50 | `draw`, `aim_in` and `aim_out` |
| `action(hand)` | 100 | Every other clip |

With a gun in each hand, each hand plays its own clips and moves only its own arm. With the other hand empty, both arms move, so the free hand can support the gun.

### Stats

Every number is a stat, so rounds, mods, the crowded changes and server overrides all change a gun the same way.

| Stat | Default | Meaning |
| --- | --- | --- |
| `damage` | 1 | Damage of each shot or pellet |
| `pellets` | 1 | Pellets in each shot. Pellets that hit one target land as one blow. A gun with more than one pellet spreads by its `cone`, widened by its spread at that moment, so a cone of 8 with a moving spread of 4 is 12 on the move |
| `speed` | 5 | Blocks a tick the shot flies |
| `gravity` | 0 | Blocks a tick the shot drops each tick |
| `true_range` | 16 | Blocks the shot keeps its full damage |
| `quarter_range` | 0 | When set, damage falls to a quarter here, then to nothing at the spent range |
| `spent_range` | 32 | Blocks after which the shot is gone |
| `cone` | 0 | Degrees from the aim that pellets of one shot may stray, as a half angle |
| `hip_spread` | 0 | Degrees of spread when settled and not aiming |
| `aimed_spread` | 0 | Degrees of spread when settled and fully aimed. Walking while aimed doubles it, up to the hip spread, unless `aimed_moving_spread` is set |
| `aimed_moving_spread` | 0 | Above 0, degrees of spread when moving while fully aimed. It settles back to `aimed_spread` over `settle_ticks`. Set it to `moving_spread` for a gun that aiming does not steady on the move |
| `moving_spread` | 0 | Degrees of spread when moving, in the air or just hit. Aiming does not steady a gun in the air or just after a hit, but moving on foot while aimed uses `aimed_spread` and `aimed_moving_spread` instead |
| `settle_ticks` | 10 | Ticks to settle from moving spread back to hip or aimed spread |
| `shaken_ticks` | 20 | Ticks after being hurt that count as shaken |
| `zoom` | 1.25 | How much aiming zooms the view, reached as the aim comes up |
| `aim_ticks` | 4 | Ticks to bring the sights up, or 0 to aim at once. A zoom of 4 or more adds 1 tick and a zoom of 8 or more adds 2 |
| `aimed_speed` | 1 | Multiplier on the holder's movement speed while fully aimed, on top of `holder_speed` |
| `recoil` | 0 | Degrees each shot kicks the view up |
| `shake` | 1 | Multiplier on the camera shake of each shot, 0 to 10. 0 turns it off for this gun |
| `recoil_settle_ticks` | 6 | Ticks the view takes to settle back |
| `push_back` | 0 | How far each shot pushes the shooter back |
| `knockback` | 0 | Knockback dealt to a target |
| `knockback_pellets` | 1 | Pellets that must hit one target to knock it back |
| `fire_interval` | 10 | Ticks between shots, or between bursts |
| `burst_shots` | 1 | Shots in each burst |
| `burst_gap` | 2 | Ticks between the shots of a burst |
| `capacity` | 1 | Rounds a `magazine` or `by_hand` gun holds, not counting the chamber. A `magazine` gun must set it. A six round cylinder is 5. An extended magazine multiplies it, such as by 1.5 |
| `reload_ticks` | 20 | Ticks for a reload with a round chambered |
| `empty_reload_ticks` | 0 | Ticks for a reload from empty. 0 uses `reload_ticks` |
| `speedloader_reload_ticks` | 0 | Ticks for a speedloader to load the gun |
| `key_reloads` | 1 | 1 lets the reload key reload the gun, 0 reloads only by holding use |
| `holder_speed` | 1 | Multiplier on the movement speed of whoever holds the gun |
| `charge_shots` | 1 | Shots one charge item gives |
| `heard_at` | 16 | Blocks the shot is heard |
| `suppressed` | 0 | 1 plays the suppressed shot sound, with no far sound or echo, and hides the muzzle flash and its sparks |
| `flash` | 1 | 1 shows a muzzle flash and lights the blocks around it, 0 does not and hides the sparks too. A flash hider sets it to 0 |
| `flash_size` | 0.4 | Blocks across the muzzle flash, 0.05 to 1 |
| `smoke` | 4 | Smoke particles in a `puff` at the muzzle. A `wisp` is one a shot whatever the number, and 0 leaves none of either. [Effects](#effects) says how a gun chooses |
| `sparks` | 4 | Spark particles at the muzzle, shown only when the muzzle flash is. They pop up like sparks from lava, which suits black powder. Set 0 for a modern gun |
| `flash_width` | 0.05 | How far the smoke and sparks spread at the muzzle |
| `clean_shots` | 0 | Shots before the gun fouls |
| `fouled_shots` | 0 | Shots while fouled before the gun chokes |
| `fouled_reload_percent` | 0 | How much longer a fully fouled gun takes to reload |
| `failures` | 1 | 1 lets a choked gun fail, 0 never fails, not even from water |
| `failure_start` | 0 | Percent chance of failing on the first choked shot |
| `failure_step` | 0 | Percent added for each choked shot after that |
| `failure_max` | 100 | Highest percent chance of failing |
| `clear_ticks` | 20 | Ticks it takes to clear a jam, by holding use or after one press, as `trigger_controls` says. Clearing throws away the jammed round and chambers the next |
| `cleaning_ticks` | 60 | Ticks of held use to clean the gun |
| `unarmoured_damage` | 1 | Damage multiplier against a target with no armour |
| `armoured_damage` | 1 | Damage multiplier against a target with armour |
| `armour_share` | 1 | Share of the target's armour and toughness that counts against the shot. Armour counts in whole points, rounded down, as it does for every hit |
| `pierces_shields` | 0 | 1 lets the shot through a raised shield |
| `limb_chance` | 1 | Multiplier on the chance to hit a limb, passed to the `HIT` event |
| `head_damage` | 1 | Multiplier on a shot or pellet that enters the target's body in its top quarter, by height. A shot that only clips the edge just above the head is a body hit |
| `bash_damage` | 3, or 4 for a two-handed gun | Damage of a bash. A bayonet sets it, such as to 6 |
| `side_recoil` | 0.25 | Largest share of the upward kick each shot kicks the view sideways, either way |
| `sneak_recoil` | 0.75 | Multiplier on the kick while sneaking |
| `bloom` | 0.5 | Degrees each hip shot adds to the spread, up to the moving spread |
| `bloom_recovery` | 4 | Degrees a second bloom fades |
| `sprint_to_fire_ticks` | 0 | Ticks after a sprint before the gun can fire or aim |
| `draw_ticks` | 0 | Ticks after the gun is drawn before it can fire |
| `sway` | 0.5 | Degrees a scope with a zoom of 4 or more sways while aimed |
| `breath_ticks` | 100 | Ticks the breath can be held to stop scope sway |
| `breath_recovery_ticks` | 60 | Ticks before the breath can be held again after any hold |
| `penetration` | 2 | Blocks in `gb_guns:penetrable` a shot can pass through |
| `penetration_loss` | 0.2 | Share of the damage lost at each block passed, compounding |

Out of range values are clamped to each stat's bounds.

Older gun files still load. The old `steady_spread` stat sets both `hip_spread` and `aimed_spread`, unless the file also sets the new stat itself. The old `aims` field is ignored, since every gun can now aim. The old `magazines` field and `magazine_scale` stat are ignored, since a gun now holds its own rounds, and the log names each file that still has them. A `magazine` gun with no `capacity` is skipped with an error in the log: set `capacity` on the gun, and multiply it in the file of each magazine gun mod. `zoom` used to default to 1 and now defaults to 1.25, so a gun that sets no zoom now zooms a little when aimed.

Every hit lands even when the target was just hurt, so pellets and fast shots are never lost to hurt immunity. A blow deals its exact damage before armour, to a thousandth of a point, where an arrow's is rounded up to a whole one. So 80% of 3 damage is 2.4.

Shots and pellets pass through up to `penetration` blocks in the `gb_guns:penetrable` tag, losing `penetration_loss` of their damage at each, and stop at the next. The tag holds glass, glass panes, leaves, wooden doors and trapdoors, wooden fences and fence gates, and fills from `c:glass_blocks` and `c:glass_panes`. Passed blocks are not broken. Any other block stops the shot.

A shot hits every living target. Unlike an arrow, it is not dodged by an enderman, turned aside by a breeze, stopped by a closed shulker or an armoured Wither, or shrugged off by a sitting Ender Dragon.

### Stat Changes

Rounds, mods and `crowded` change stats with `set`, `multiply` or `add`:

```json
"changes": {
"heard_at": {"set": 8},
"damage": {"multiply": 0.95}
}
```

Changes apply in the order round, then mods, then crowded. Each stat takes every `set` first, then every `multiply`, then every `add`, so a suppressor that sets 8 and a subsonic round that halves give 4 whichever is fitted first.

### Ammo And Mods

A `gun_ammo` file has `items`, `changes` and [`effects`](#effects). A `gun_mods` file has `items`, `slot`, `changes`, `effects`, an optional `worn` item and an optional `on_guns`. Each shot costs a damageable mod one point. A worn out mod turns into its `worn` item, or is gone when there is none.

A gun's tooltip names the slot of each fitted mod. `barrel`, `finish`, `magazine`, `muzzle`, `optic`, `stock` and `underbarrel` have translated names. For any other slot, add `item.gb_guns.slot.<slot>` to your language files, or the tooltip shows the slot's own name.

`on_guns` changes a stat by another amount on the guns it names, by gun id. A stat it lists replaces the mod's own change to that stat on that gun, and every other stat keeps the mod's own. This suppressor is heard at 8 blocks, or 12 from a rifle:

```json
{
"items": "examplemod:suppressor",
"slot": "muzzle",
"changes": {
"heard_at": {"set": 8},
"damage": {"multiply": 0.95}
},
"on_guns": {
"examplemod:rifle": {"heard_at": {"set": 12}}
}
}
```

### Effects

`effects` gives a gun, a round or a gun mod something it does besides changing stats. Every effect is optional, and so is every field in it:

```json
{
"items": "my_mod:laser_flashlight",
"slot": "underbarrel",
"effects": {
	"light": {"level": 10},
	"laser": {"color": "#20FF20"}
}
}
```

| Effect | Field | Default | Meaning |
| --- | --- | --- | --- |
| `non_lethal` | none | `false` | `true` makes the gun's shots unable to kill |
| `tracer` | `ticks` | 40 | Ticks the path of the shot stays in view, 1 to 1200 |
| | `color` | `#FFB347` | Colour of the path |
| `light` | `level` | 12 | Light level where the light falls, 1 to 15 |
| | `range` | 16 | Blocks the light reaches, 1 to 64 |
| | `cone` | 20 | Degrees either side of the aim in which the `LIGHT` event counts a creature as lit, 1 to 90 |
| `laser` | `range` | 64 | Blocks the beam reaches, 1 to 128 |
| | `seen_from` | 16 | Blocks from the beam within which the `BEAM` event counts a creature as seeing it, 0 to 64 |
| | `color` | `#FF2020` | Colour of the beam |
| `outline` | `range` | 16 | Blocks within which creatures are outlined, 1 to 128 |
| `muzzle_smoke` | none | `puff`, if nothing on the gun sets it | The smoke each shot leaves at the muzzle: `puff`, a cloud of dark smoke with pale specks, or `wisp`, one thin wisp of pale smoke |

A colour is `#RRGGBB` or the name of a chat colour, such as `aqua`.

A gun has its own effects, those of its chambered round and those of every fitted mod. When two of them give the same effect, the round's replaces the gun's, a mod's replaces both, and the mod whose slot name comes last in the alphabet replaces the others. `non_lethal` counts when any of them sets it.

- **Non-lethal** shots do their damage as usual, but a blow that would kill a mob or a player leaves it at 1 health instead and calls `SUBDUED`. This comes before a totem of undying, so no totem is used up. Another such blow at 1 health calls `SUBDUED` again. Any other damage still kills, bashes included.
- **Tracers** draw the path of each shot or pellet. Every player within 128 blocks of the path sees it, and it fades out over the second half of its time.
- **A gun light** starts off. The interact key switches it when the player looks at nothing that can be used. With a light in each hand, one press switches both off if either is on, and both on otherwise. It lights the free space in front of whatever the holder looks at, through real light in the world, so every player sees it. Water still flows through the lit space, and a fire or a portal can still be lit in it. The gun remembers whether its light is on, but only lights the world while it is held.
- **A laser** draws a beam from the gun's `barrel`, where each player sees the gun drawn, to the first thing in its way, with a dot where it lands. A `barrel` drawn inside a block, as a crawling player's often is, starts the beam where the gun goes in, and one held past a target at point-blank range starts it just short of the target. A gun with no `barrel`, or one that is not drawn, such as in first person while the HUD is hidden, starts its beam where the muzzle usually is, and closer to the eye when the target is near. Every player who has the holder in view sees it. It is hidden while the gun is lowered for a sprint.
- **An outline optic** outlines creatures through walls while the gun is fully aimed. Only the player who aims sees it. It leaves out armour stands and anything invisible to that player.
- **A wisp of smoke** starts at the gun's `barrel` in first and third person, rises and is gone in 10 ticks. It is at most a quarter of a block wide and 40% opaque. A gun's holder has at most 3 at once, and the oldest goes first, so automatic fire never builds a cloud. A suppressor or a flash hider does not remove it. It is the particle `gb_guns:muzzle_wisp`, so a resource pack changes it in `assets/gb_guns/particles/muzzle_wisp.json`.

A gun light and a laser work in either hand, for players and for mobs.

A player who crawls or swims holds the gun up in front of their face, so their shots and gun lights start there. Smoke, sparks, tracers and thrown cases do too, and so do the points that `BEAM` and `LIGHT` give. The game draws a gun low and to the side in the first person view, so the shooter, and anyone spectating through their eyes, sees them start at that lower point instead, or just under the middle of the screen once the shooter aims. The server can't tell when a shooter has switched to the third person view, so they still see puffs of smoke, sparks and tracers from the lower point there. A wisp of smoke and a laser's beam start at the gun as each player sees it, in every pose. Without a `barrel`, a crawling player's beam starts in front of their face too. For everything else, mobs always use the standing start point.

## Gun Feel

Every gun gets these with no extra data, apart from casings, which need an item to draw. The server decides each shot and hit and tells the clients what to draw. The module's own sounds are stand ins made from the game's sounds. A resource pack or a mod replaces any of them by defining the same event in `assets/gb_guns/sounds.json`, or a gun names its own.

| Effect | What it does | How a gun changes or drops it |
| --- | --- | --- |
| Muzzle flash | A flash at the end of the barrel for 2 ticks, seen within 128 blocks, that also lights the blocks around it. It never covers the screen, however close | `flash_texture`, `barrel` and `flash_size`. `flash` at 0 or `suppressed` at 1 drops it |
| Muzzle smoke | Smoke at the muzzle, seen within 32 blocks. While a shooter aims in first person, none of the smoke or sparks from their own gun are drawn over the middle third of their screen, by width and by height. Others still see it | `smoke` and [`muzzle_smoke`](#effects). `smoke` at 0 drops it |
| Casings | A casing leaves the gun, bounces, clinks and lies for 3 seconds, then fades | `casing`. Leave it out for none |
| Impacts | A sound and particles that suit the block | `impacts` |
| Hit mark | A mark on the crosshair for 6 ticks and a sound, for the shooter only | `hit`, `headshot` and `kill` |
| Camera shake | The shooter's view shakes by a tenth of the gun's `recoil`, for 6 ticks, up to 3 degrees | `shake`. 0 drops it |
| Near miss | A crack for each player a shot passes within 2 blocks of. The shooter and anyone it hits do not hear it | `near_miss` |
| Echo | A short echo with a roof within 16 blocks overhead, a long tail in the open. Leaves and water are not a roof | `enclosed_echo` and `open_echo` |

### Feel Sounds

These go in the gun's `sounds`, beside `shot` and the rest:

```json
"sounds": {
	"shot": "my_mod:pistol_shot",
	"far_shot": "my_mod:pistol_far",
	"casing": "my_mod:brass",
	"impacts": {"metal": "my_mod:clang"},
	"near_miss": "minecraft:intentionally_empty"
}
```

| Key | Default |
| --- | --- |
| `enclosed_echo`, `open_echo` | `gb_guns:echo.enclosed`, `gb_guns:echo.open` |
| `casing` | `gb_guns:casing` |
| `impacts` | `gb_guns:impact.<kind>` for each kind it leaves out |
| `hit`, `headshot`, `kill` | `gb_guns:hit`, `gb_guns:headshot`, `gb_guns:kill` |
| `near_miss` | `gb_guns:near_miss` |

Set any of them to `minecraft:intentionally_empty` to play nothing. A gun with no `shot` sound, or a suppressed one, has no echo.

`shot` fades out and `far_shot` fades in with distance, so from 32 blocks on only `far_shot` plays. A shot is sent to players within `heard_at`, but a sound file still fades out over its own `attenuation_distance`, 16 blocks unless `sounds.json` says otherwise. Set that on every shot sound that should carry further, above all on `far_shot`.

### Casings

A semi automatic, automatic or burst gun throws its casing out as it fires. A pump or bolt gun throws it out halfway to its next shot, as it is worked. A `by_hand` gun with no `chamber` step and no pump or bolt, such as a revolver, keeps its casings and drops them all when it is reloaded. A casing is drawn at half the size its item has on the ground, by players within 48 blocks. It is only a picture: nobody can pick it up.

### Impacts

| Kind | Blocks |
| --- | --- |
| `metal` | Blocks that sound like metal, copper, chains, lanterns, anvils, netherite, heavy cores, vaults or trial spawners. A `ricochet` sound and sparks come with it |
| `glass` | Blocks that sound like glass |
| `wood` | Blocks an axe mines |
| `dirt` | Blocks a shovel mines, such as sand and gravel |
| `stone` | Blocks a pickaxe mines |
| `water` | The surface of water a shot goes into |

Any other block plays its own hit sound. To choose the kind of a block yourself, add it to the block tag `gb_guns:impact/<kind>`, for every kind but `water`. A tag wins over everything else. A shot plays each sound once a tick, however many pellets land.

### Hit Marks And Shake

A headshot has a stronger mark than a hit, and a kill a stronger one again. A volley shows one mark, the strongest. A hit the target takes no damage from, such as one a shield stops, shows none, and so does an armour stand. The mark sits at the centre of the screen in first person, aiming or not.

An explosion shakes the view of every player near it, up to 6 blocks for each point of its power and most at its centre. This covers every explosion in the world, not only those from guns, but not wind bursts, which do no harm. Each player turns the shake down or off with the `cameraShake` [setting](#settings).

## Drawing Gun Mods

A fitted gun mod shows on the gun wherever the gun is drawn: in both hands, on other players and mobs, in an inventory, in an item frame and on the ground. It takes two resource pack files and no code. A gun or a mod with no file is drawn as it always was. If a resource pack's file has a mistake, it is skipped with an error in the log and the file with the same name in a lower pack is used. Gun, ammo and mod data files have no such fallback: a broken one is left out.

`assets/<namespace>/gun_models/<gun item>.json` says where each slot sits on the gun's own item model:

```json
{
"slots": {
"barrel": {"at": [8, 11, 2], "standard": "examplemod:item/pistol_barrel"},
"muzzle": {"at": [8, 11, -4], "on_muzzle": true},
"optic": {"at": [8, 13, 8]}
}
}
```

| Field | Default | What it does |
| --- | --- | --- |
| `at` | required | Where the slot is on the gun's model, as `[x, y, z]` in model pixels |
| `on_muzzle` | false | The slot sits at the end of the barrel, so a barrel that moves the muzzle carries it along |
| `standard` | none | A model to draw while nothing in the slot has a part of its own. Use it for a piece a mod takes the place of, such as a stock or a magazine, and leave that piece out of the gun's model |

`assets/<namespace>/gun_mod_models/<mod item>.json` says what a mod looks like on a gun:

```json
{
"model": "examplemod:item/long_barrel",
"moves_muzzle": [0, 0, -4],
"on_guns": {
"examplemod:rifle": {"model": "examplemod:item/long_rifle_barrel", "moves_muzzle": [0, 0, -6]}
}
}
```

| Field | Default | What it does |
| --- | --- | --- |
| `model` | none | The part to draw. The middle of its model, `[8, 8, 8]`, lands on the slot's `at` |
| `moves_muzzle` | none | How far the part moves the end of the barrel, in model pixels. The flash, the wisp of smoke, a laser's beam and every `on_muzzle` slot follow it. A mod in an `on_muzzle` slot, such as a suppressor, moves all but the slots |
| `on_guns` | none | Another `model`, `moves_muzzle` or both for the guns it names, by gun item id. A field an entry leaves out stays as it is for every other gun |
| `textures` | none | Textures to swap on the gun and its standard parts, from the old id to the new one. A finish is a mod with only this. The other fitted mods keep their own textures. When two mods swap the same texture, the slot that sorts last by name wins |

The parts are ordinary item models and need no list anywhere. Their `display` settings are not used, since the gun's own apply. In an inventory and in an item frame, a gun whose mods reach outside the square around the bare gun is centred where the bare gun was, and drawn smaller if it is still too big for that square. Keep textures under `textures/item/` or `textures/block/`, so they are in the block atlas. A broken file is skipped and named in the log.

The gun and the parts have to be plain baked models. A gun drawn by code, with `builtin/entity` as its model, shows no mods. Materials a model gets from Fabric's renderer API, such as a glow, are lost on a gun with a `gun_models` file. An effect another mod wraps around the gun's model shows only while nothing is fitted.

## Hooks

`GunEvents` lets a mod change what the module does:

| Event | Use |
| --- | --- |
| `FIRED` | Hear every shot, for example to raise a heist's heat. A volley whose pellets all miss has no projectile. `tracer` says whether the round was a tracer. `stats` holds the final stats the gun fired with, after its round, its mods and every `STATS` listener, and `heardAt` is the `heard_at` among them. Read those rather than the gun, whose mods are worn by then. The gun takes its own wear after `FIRED`, so the shot that breaks it is still heard with it |
| `LAUNCH` | Fire an entity of the mod's own, such as a harpoon or a flare, in place of the bullet. A listener gets the shooter, the hand, the gun, the round and the final stats, and returns a `ProjectileEntity`, or nothing to leave the shot alone. The first listener to return one wins |
| `HIT` | Change the damage of a hit, for headshots, silver against vampires or a server wide damage scale |
| `CUE` | Add an effect of the mod's own, such as a moving part on the gun's model, to a shot, a misfire, a jam, a clear, a cleaning, a reload step, an inspect or a bash |
| `STATS` | Change a gun's stats for one holder. A listener gets the holder, the gun and its stats, and returns the stats to use. To look the gun up inside a listener, use `GunInfo.of`: `GunInfo.held` runs `STATS` again and never ends |
| `MAY_HANDLE` | Say whether a holder may do something with a gun other than aim and fire it: `RELOAD`, `CLEAR`, `CLEAN`, `INSPECT`, `BASH`, `SWITCH_LIGHT` or `FIT_MOD`. Every listener has to agree. `RELOAD` covers loading by hand in an inventory too. A reload, a clear or a cleaning already under way stops once it is refused. For example, HeistCraft's downed players may only fire. `SWITCH_LIGHT` covers the interact key, not `GunLight.turn`, and `FIT_MOD` covers the inventory, not `FittedMods.fit` or `FittedMods.takeOff`. It runs on the client too, so answer from something the client knows. The ammo counter asks `RELOAD` every tick for each gun in hand, and a listener that only the server can answer leaves the reload prompt showing |
| `WORN_SUPPLIES` | Add worn items, such as a bandolier, to the ammo carriers searched first |
| `MOD_REFUSED` | Hear a gun mod being refused, with the line shown to the player. It runs on the client and the server |
| `IDLE_INTERACT` | Use the interact key when it finds nothing to use and the player holds no gun light, for example to switch a part of the mod's own gun |
| `SUBDUED` | Hear a non-lethal shot leaving a mob or a player at 1 health, for example to knock a guard out. It gets the target and the damage source, and `GunShooting.hit(source)` gives the rest of the hit |
| `BLOCK_HIT` | Hear a bullet or a pellet stopping on a block, for example to blow a lock off an iron door. It gets the shooter, the block hit, the point the shot left, the gun and the round. A block the shot passes through does not count, and by default that includes a wooden door (see `penetration`) |
| `TRACER` | Hear where a tracer flies, for example to make a guard who sees it look for the shooter. It gets the shooter, the gun, the round and both ends of the stretch |
| `BEAM` | Hear where a laser shines, for example to make guards look for its owner. It gets the holder, the hand, the gun, both ends of the beam, the entity it lands on, if any, and the creatures that can see it |
| `LIGHT` | Hear what a gun light falls on. It gets the holder, the hand, the gun, both ends of the light, the block it lands on, if any, and the creatures it lights |

`BEAM` and `LIGHT` run on the server every 5 ticks while the laser or the light is on. A creature sees a beam when part of it is within `seen_from` blocks, within 80 degrees to each side and 60 up or down of where the creature looks, and not behind a block. This is checked at the part of the beam nearest the creature and at points along it at most 4 blocks apart. A creature is lit when it is within the light's `range` and `cone` and not behind a block. Neither list holds the holder, spectators or armour stands.

`BLOCK_HIT` and `TRACER` run on the server, and only for a living shooter. A volley calls them once for each pellet, after every pellet has landed, so a listener that changes a block does not change where the other pellets go. A shot ends at its `spent_range`: a block past it is never reported, and the last stretch of a tracer ends there. A block placed over a flying bullet counts like one in its way. A single bullet calls `TRACER` every tick with the stretch it flew in that tick, and each stretch starts where the last one ended.

Do not add the entity from `LAUNCH` to the world. The module sets its owner, puts it at the shooter's eye, sends it off with the gun's `speed` and the shot's spread, and spawns it. The shot still uses the round and wears, kicks and sounds like any other, and `FIRED` gets the entity as its `projectile`. One entity replaces the whole shot, however many pellets the gun has. What it does in flight and when it lands is up to the mod: the gun's damage, range and `HIT` do not apply to it.

A `HIT` listener gets the shooter, the target, the bullet, the point on the target's body where it hit, the gun, the round, how many pellets landed, whether the blow knocked the target back, and the limb chance. To act once the damage has been dealt, read the same hit with [`GunShooting.hit`](#using-guns-from-code).

A mob reloads only when it implements `GunHolder`, which gives the module a `GunSupply` to take rounds from. A supply that says it is `free` never runs out. The module tracks how steady a mob is and soaks its gun under water on its own, so a mod's mobs need no tick code.

## Using Guns From Code

`GunInfo` says what a gun's data file holds, with server overrides applied:

| Method | What it does |
| --- | --- |
| `of(world, gun)`, `of(world, id)` | The gun of a stack, or the gun with an id. Nothing when the stack is not a gun or has no data file |
| `held(holder, hand)` | The gun in a hand, with the changes from its round, its gun mods, a full other hand and `STATS` applied |
| `held(holder, hand, gun)` | The same for a gun in neither hand, such as one slung on a mob's back, as it would be in that hand |
| `parse(id, json)` | Reads a data file with no world, for a mod's unit tests. Unit tests have no item tags, so `fires` and the like only match items the file names one by one |
| `with(mods)` | The gun with the changes of some gun mods applied, for checking what mods do together. Pass every mod in one call, on a gun from `of` or `parse`: a second call starts from the changed stats, and a `held` gun already counts its own mods |

It gives the gun's `id`, `hands`, `action`, `feed`, `stats` and `modSlots`, and says whether a stack is a round it `fires`, a speedloader for it (`speedloadedBy`) or an item that mends it (`repairedBy`). `takes(mod, slot)` says whether a slot lists a gun mod. A mod only goes in the slot its own file names, so ask with `GunModInfo.slot()`.

`GunModInfo` says what a gun mod's data file holds: its `slot`, whether it `describes` a stack and what it is `wornInto`. `of(world, mod)` finds a stack's file, and `parse(json)` reads one with no world.

`Fouling.of(stats, wear)` says whether a gun with those stats is `CLEAN`, `FOULED` or `CHOKED` after that much wear, such as for a tooltip.

`GunShooting` works a gun from code, such as a mob's attack goal. Call it on the server:

| Method | What it does |
| --- | --- |
| `fire(world, shooter, hand, leastSpread, target)` | Fires the gun in the hand and says what happened: `FIRED`, `MISFIRE`, `JAMMED`, `BLOCKED` or `NOT_READY`. `leastSpread` is the least the aim may stray, in degrees. `target` may be null, and then the shot goes where the shooter looks |
| `ready(holder, hand)` | Whether the gun is loaded and works, and a player has it up after a draw or a sprint. It does not wait for the pause between shots |
| `ready(holder, hand, gun)` | The same for a gun in neither hand, as it would be in that hand. A player's draw pause counts from the item now in the hand, and drawing the gun starts it again |
| `loaded(holder, hand)` | Whether a pull of the trigger would fire the gun once the holder has it up. It is the same as `ready`, but does not wait for a sprint or the draw. It gives the same answer on the client |
| `canReload(holder, hand)` | Whether the gun has room and the holder has rounds for it |
| `startReload(holder, hand)` | Starts a reload and says whether it did. A jammed gun has to be cleared first: a mob does that by using the hand that holds it, with `setCurrentHand` |
| `reloading(holder)`, `stopReloading(holder)` | Whether the holder is reloading, and stopping it. The gun keeps the steps already done |
| `hit(source)` | The hit a gun's damage came from, with everything a `HIT` listener gets. Use it from a damage or death event, such as Fabric's `AFTER_DAMAGE`. It is there only while that damage is dealt, and is nothing for any other damage or when the bullet has no living shooter |
| `piercesShields(source)` | Whether damage comes from a gun's shot that goes through shields, because its gun, round or gun mod sets [`pierces_shields`](#stats) or the gun has the Piercing enchantment. Vanilla shields already follow both. Ask it for a mob that blocks with its own rules |
| `aiming(player)` | Whether the player is aiming |
| `aim(player, aiming)` | Raises or lowers a player's gun on the server from the next tick, for a gametest whose player has no client. It does not reach a real player's screen, and their aim key overrides it |
| `round(projectile)` | The round a projectile was fired with, or nothing when it is not a gun's bullet |

`fire` is one pull of the trigger for one shot. The caller decides when a mob fires next, using the gun's `fire_interval` and burst stats from `GunInfo`.

`GunLight` works the light on a held gun:

| Method | What it does |
| --- | --- |
| `fitted(holder, hand)` | Whether the gun in the hand has a light |
| `on(holder, hand)` | Whether that light is on |
| `turn(holder, hand, on)` | Turns the light on or off and says whether that changed anything. Call it on the server, for example to light a guard's way at night |

`GunContents` reads and writes what is in a gun: the chambered round, the other rounds, the charge, wear, and whether it is jammed or soaked. `GunContents.of(gun)` reads it, and `GunContents.loaded(chamber, rounds).putIn(gun)` hands out a loaded gun, for a loot table, a mob's kit or a test. `putIn` takes only guns, and it does not check the gun's capacity.

`FittedMods` reads the server's gun mod data, so test fitting mods in a gametest rather than a unit test. To unit test what a mod does to a gun, read both files with `parse` and use `with` and `takes`.

## Settings

Each player has two settings of their own, in the config screen or with `/gunsclient`, such as `/gunsclient controls cameraShake 50`. They are kept in `config/gb_guns/client.json` and never sent to the server:

| Setting | Default | What it does |
| --- | --- | --- |
| `aimToggle` | off | Aims with one press and lowers with the next, in place of holding use |
| `cameraShake` | 100% | How much shots and explosions shake the view. 0% keeps it still |

`GunsConfig` in the API holds both settings and their spec. `ConfigScreens.create(GunsConfig.SPEC, parent)` from the `config` module shows them on a screen of their own, and passing `GunsConfig.SPEC` [after the parent](config.md#settings-of-other-modules) shows them on a mod's own screen. Code reads them with `ClientSettings.value(GunsConfig.AIM_TOGGLE)` and `ClientSettings.value(GunsConfig.CAMERA_SHAKE)`.

Each world keeps its gun settings in `<world>/gb_guns/gun-settings.json`, as stat overrides by gun id:

```json
{
"nightborn:wheellock_pistol": {"reload_ticks": 120}
}
```

The file is read when the world opens. Operators (permission level 2) change it in game with `/guns settings list <gun>`, `get <gun> <stat>`, `set <gun> <stat> <value>` and `reset <gun> [stat]`, which apply at once and save the file.

When the file does not exist, the module writes one with no overrides. A file that cannot be read is kept as it is, and no overrides apply.
