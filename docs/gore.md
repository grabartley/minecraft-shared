# Gore

The `gore` module (mod id `gb_gore`) runs lost limbs, bleeding, wounds, crawling and blood in our mods. It keeps each body's state, works out which part a hit lands on, cuts parts off, bleeds the body, slows it down for what it lost, makes a legless body crawl, and draws wounds, severed pieces and blood on the client.

Mods import only from `com.grahambartley.shared.gore.api` and, in client code, `com.grahambartley.shared.gore.client.api`. Every other package is internal and can change in any release.

Which mobs can lose parts is each mod's data. The module ships none, so a mod that adds no body rules only maims players.

The test server's fixtures are worked examples: body rules for zombies, husks, zombie villagers, vindicators, evokers and piglin brutes in `test-server/src/main/resources/data/minecraft/gb_gore/body_rule/`, and a migration fixture in the test server's own namespace.

## Adding Gore To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. The module draws with GeckoLib, at the version in [Fabric, Loom And GeckoLib](design.md#fabric-loom-and-geckolib) or newer, and does not nest it. The mod depends on GeckoLib itself, as Nightborn and HeistCraft already do.
3. Nest the [`config`](config.md) module too, at the same version. Gore keeps the player's [gore level](#gore-level) in it.
4. Add a [body rule](#body-rules) for each mob type that can lose parts.
5. Add the mod's weapons, projectiles and damage types to the module's [tags](#tags) where the defaults do not cover them.
6. Add any [hooks](#hooks) the mod needs.
7. A mod that already had gore adds the steps in [Moving A Mod Onto The Module](#moving-a-mod-onto-the-module).
8. Show the [gore level](#gore-level) on the mod's settings screen if it has one.
9. The module ships its own lines in 7 languages. A mod rewords any of them by adding the same keys to its own `assets/gb_gore/lang/` files.

## What Happens To A Body

Each living entity can carry a body, the `gb_gore:body` attachment. It is saved with the entity and synced to every client. A body records each lost part, when it was lost, how long its wound bleeds, and an open gash. A part is whole, missing, or replaced by a fitted limb such as Nightborn's silver limb.

### Losing A Part

Every hit that does damage is read as a blow. A hit cuts a part off when all of these hold:

- Gore is on, no mod's [`MAY_LOSE_PART`](#hooks) listener objects, and the victim can be maimed: a player when `playersMaimed` is on (and, when the attacker is a player, only with PvP on), or a mob whose body rule says `maimable`.
- The blow cuts: it is severing, or it took at least `massiveBlow` percent of the victim's maximum health. A blow that is barred never cuts.
- The blow took at least `strongBlow` percent of the victim's maximum health.
- The victim is open to it: staggered, or below `badlyHurt` percent of its maximum health. A body rule with `only_when_staggered` needs the stagger.
- No part came off the victim in the last 10 seconds.
- A roll lands under `severChance` percent, times the body rule's `chance_scale`.

A blow is severing when the attacker's [cutting](#body-rules) allows it, or when its damage type is in `gb_gore:severing`. It is barred when its damage type is in `gb_gore:never_severs`, when the projectile is in `gb_gore:never_severing_shots`, when a player hits with an empty hand, when nothing struck it and it was no explosion, or when the attacker cuts only `marked` blows and this one is not.

Where the hit landed picks the part:

| Hit | Part |
| --- | --- |
| A player's melee hit | Where the player was looking, through the body's [zones](#body-zones) |
| A projectile | Where it entered the body |
| A mob's melee hit | A part picked by the zones' `mob_weights` |
| An explosion or any other indirect hit | Any limb |

A normal hit only ever takes an arm or a leg. The head comes off only when a mod cuts it, for example on a killing blow, with `Blows.beheads` or `Blows.takesHead` ([Hooks](#hooks)).

A part that comes off sprays blood, throws the piece, plays a cut sound and opens a wound. Cutting off a replaced part does none of that and opens no wound.

### Bleeding

A fresh wound bleeds for `bleedSeconds`, losing 1 health every `bleedPulseSeconds`. Bleeding never takes a body below 2 health, so it weakens but does not kill on its own. A player stops the bleeding by using an item in `gb_gore:sears_wounds` (a torch, a soul torch or flint and steel), which costs up to 2 health, never below 1. Flint and steel also loses one point of durability. Torches have no durability and are not used up.

Entity types in `gb_gore:bloodless` never bleed or spray blood. By default these are skeletons, armour stands, the wither, iron and snow golems, blazes, breezes, slimes, magma cubes, vexes, allays and shulkers.

### Limb Costs

Lost parts cost the body speed, jump, attack speed, reach and step height, through five attribute modifiers, `gb_gore:lost_limb_speed`, `_jump`, `_attack_speed`, `_reach` and `_step`. The costs come from the [limb costs](#limb-costs) data. A body that is flying with an elytra, or that a mod says is aloft, pays no leg costs.

A lost arm drops what its hand held. A mob drops it only when it could drop that item on death, so a mob's spawn gear is not handed out. A player who loses the main arm moves the off hand's item into the main hand and fights with the other arm. A body with one arm holds nothing in its off hand: a player's off hand item goes back to the inventory, or to the ground when there is no room. A body cannot use an item in `gb_gore:two_handed` (a bow or crossbow by default) unless it has both arms and at least one leg. This holds for players and for vanilla mobs that shoot a bow or crossbow, such as skeletons, strays, pillagers and piglins. Eating and drinking still work. A mob with no arms cannot attack, unless its body rule says `bites_without_arms` and it still has a head.

### Crawling

A body with no legs crawls: it lies as low as a swimming player of its size, at most 0.6 blocks tall or 0.3 for a baby, and cannot sprint. It stands again when it is whole and has room. A crawling body cannot ride a living mount. A body that is aloft does not crawl.

A mod can make a whole body crawl with the `CRAWLS` [hook](#hooks), for example a downed player. It lies low, cannot sprint and cannot get on a living mount, as a legless body does, even when it is aloft. A body already riding stays on until the mod takes it off, and crawls after that. It pays no leg costs, and a player does not get the slower pace vanilla gives a crawling player, so the mod sets the pace and the jump with attribute modifiers of its own.

A crawling player lies flat the way vanilla draws a crawling player. A mob that is legless, or that `CRAWLS` names, lying low and drawn by a vanilla renderer is laid flat on its belly the same way. The module only lays the body flat and does not follow where the mob looks. A legless drowned that swims is laid flat too, and its own renderer still leans it with its dive, much as vanilla leans a swimming player. A mob with legs that swims, such as a drowned, keeps only its own swimming tilt. A mod that draws its mobs with GeckoLib lays them down with its own animation, as Nightborn's `CrawlAnimator` does.

A body with one leg hobbles. `Hobbling.of(entity, limbSwing)` says which leg it stands on and whether it stands still, walks or flinches from a hit, or nothing when it does not hobble. It does not hobble when it is aloft, riding, or not standing upright. `Gait.of(limbSwing)` says whether a body is still, walking or running. The module only says how the body moves. Each mod plays its own GeckoLib animation for it, as Nightborn's `HobbleClip` does, since the clips belong to the mod's models.

## Data Files

Data packs hold three kinds of file, each read from `data/<namespace>/gb_gore/<folder>/<name>.json`. All three are synced to clients.

### Body Rules

A body rule says whether a mob type can lose parts and how it cuts others. Its id is the entity type's id, so a rule for zombies is `data/minecraft/gb_gore/body_rule/zombie.json`. An entity type with no rule cannot be maimed and cuts with its weapon. A rule that names no entity type is logged at start up and ignored.

```json
{
"maimable": true,
"cutting": "all",
"bites_without_arms": true
}
```

| Field | Default | Meaning |
| --- | --- | --- |
| `maimable` | required | Whether the mob can lose parts |
| `only_when_staggered` | `false` | Only a staggered mob can lose parts, not one that is badly hurt |
| `chance_scale` | `1` | Multiplier on `severChance`, and on the chance a mod gives `Blows.cut`, from 0 to 1 |
| `cutting` | `weapon` | How this mob's own blows cut: `weapon` (melee with an item in `gb_gore:severing_weapons`), `all` (any melee blow) or `marked` (only blows whose damage type is in `gb_gore:severing`, and nothing else ever cuts) |
| `bites_without_arms` | `false` | The mob still attacks with no arms while it has a head |
| `stands_when_maimed` | `false` | Carried for mods that make maimed mobs flee, to say this one stands and fights |

A mob that cannot be maimed takes none of `only_when_staggered`, `chance_scale` or `stands_when_maimed`.

### Body Zones

`gb_gore:humanoid` in `body_zones` sets where on a body each part sits, as shares of the body's height and half width. The module ships it with these values.

| Field | Default | Meaning |
| --- | --- | --- |
| `head` | `0.25` | The top share of the body that is the head |
| `hip` | `0.375` | The bottom share that is the legs |
| `trunk` | `0.5` | The share of the half width, from the middle, that is the trunk. Outside it are the arms |
| `mob_weights` | head 1, arms 5, legs 4 | The weight of each part when a mob's melee hit picks one |

`head` and `hip` must add up to less than 1, `trunk` must be below 1, and at least one limb needs a weight above 0.

### Limb Costs

`gb_gore:humanoid` in `limb_costs` sets what each loss costs. Each loss can set `movement_speed`, `jump_strength`, `attack_speed` and `reach` as a share from -1 to 0, `step_height` in blocks from 0 to 1, and `sprint` (false stops sprinting). Costs add up, and no share goes below -1.

| Loss | Shipped cost |
| --- | --- |
| `one_leg` | Speed -0.4, jump -0.1, no sprint |
| `both_legs` | Speed -0.75, jump -1, reach -0.4, step height 0.4, no sprint |
| `crawl_one_arm` | Speed -0.1, added when crawling with one arm |
| `crawl_no_arms` | Speed -0.15, added when crawling with no arms |
| `main_arm` | Attack speed -0.25 |
| `off_arm` | None |
| `both_arms` | None |
| `replaced_leg` | Speed -0.15, for each replaced leg |
| `replaced_arm` | Attack speed -0.15, for each replaced arm |

## Tags

| Tag | Default | Use |
| --- | --- | --- |
| item `gb_gore:severing_weapons` | `#minecraft:swords`, `#minecraft:axes` | Weapons that cut for a body whose cutting is `weapon` |
| item `gb_gore:sears_wounds` | torch, soul torch, flint and steel | Items that stop bleeding |
| item `gb_gore:two_handed` | bow, crossbow | Items that need both arms and a leg |
| damage type `gb_gore:severing` | none | Blows that always cut |
| damage type `gb_gore:never_severs` | the module's bleeding and searing, `#minecraft:is_fire`, `#minecraft:is_fall` | Blows that never cut |
| damage type `gb_gore:weapon_blows` | `minecraft:player_attack`, `minecraft:mob_attack` | Damage types that count as melee |
| entity type `gb_gore:shots` | `gb_guns:bullet` when the guns module is loaded | Projectiles whose hit sprays blood from where they entered |
| entity type `gb_gore:never_severing_shots` | `gb_guns:bullet` when the guns module is loaded | Projectiles that never cut |
| entity type `gb_gore:bloodless` | see [Bleeding](#bleeding) | Bodies that never bleed or spray |

The module adds its bleeding and searing damage types to the vanilla tags that let them pass armour, shields, enchantments, effects, resistance and the hurt cooldown, and that stop knockback.

## Hooks

`GoreEvents` lets a mod change what the module does on the server:

| Event | Use |
| --- | --- |
| `STAGGERED` | Say a body is staggered, so it can lose parts before it is badly hurt. Nightborn's held and stunned bodies |
| `MAY_LOSE_PART` | Say a body may not lose parts now, for a mod's own switch such as HeistCraft's `dismembermentEnabled`. Every listener has to agree, so one mod's switch stops the cuts of every mod in that world. It covers the module's cuts, `Blows.cut`, `Blows.beheads` and `Blows.mayTakePart`, but not `Bodies.sever` |
| `BLOW` | Change how a blow reads: severing, barred, or a shot. Nightborn's hunting knife, bite and stake. It runs once for each hit that does damage, and once on death |
| `BLEEDS` | Say a body bleeds or not, over the `bloodless` tag. A vampire always bleeds |
| `BLEED_TICKS` | Change how long a new wound bleeds. A vampire's wound bleeds for 20 seconds |
| `BLEED_PULSE` | Handle a bleed pulse instead of the health loss. A vampire loses blood instead |
| `ALOFT` | Say a body is off the ground, so it pays no leg costs and does not crawl. Nightborn's bat and mist forms, and levitation |
| `CRAWLS` | Say a body crawls although it has its legs. HeistCraft's downed players. It runs on the client too, for the pose, the pace and the drawing, so answer from something the client knows, such as a synced attachment or attribute modifier |
| `CUT` | Hear each part that comes off, with the body before and after and whether the part was replaced. Nightborn's flee choice, silver limb shedding and regrowth |
| `SPRAY` | Choose the blood a hit sprays. By default a projectile in `gb_gore:shots` sprays `Spray.SHOT` and nothing else sprays on a plain hit. Nightborn's bite, stake and silver sprays, and HeistCraft's pellet scatter |

A mod also calls the module directly:

- `Bodies.state`, `missing`, `sever`, `restore`, `heal` and `keep` read and change a body. `Bodies.sever` runs everything a cut does, so a mod's own cuts, such as a beheading, look and play the same.
- `BodyState` is a body's saved state. `fit` and `takeOff` give a copy with a fitted limb put on or taken off, `withParts` one with other parts, and `limbsLost` counts what is gone. `LostPart.regrowing` adds regrow data to a part. `Bodies.keep` puts the new state on the entity. Nightborn's silver limbs and regrowth use these.
- `BodyRule.of(entity)` gives the entity's [body rule](#body-rules).
- `Wounds.gash`, `closeGash`, `close` and `bleeding` open and close wounds.
- `Sprays.spray(entity, spray, yaw, entryShare)` sends a burst of blood to every client that can see the entity. `Sprays.yaw(entity, source)` gives the direction away from whatever struck it, and `Sprays.yaw(entity, from)` the direction away from another entity. A `Spray` is a number of drops, a height, a speed, a spread, whether it sprays all around, and a number of pools. `Spray.SEVER`, `Spray.SHOT` and `Spray.SCATTER` are the module's own.
- `BloodParticles.DROP` is a single drop of blood, for blood that does not come from a wound, such as a trail on the ground. Spawn it like any vanilla particle, with `ServerWorld.spawnParticles` or `World.addParticle`. It falls, leaves a splat where it lands, and follows each player's [gore level](#gore-level) and vanilla Particles option. Nightborn's blood trails and boss attacks use it.
- `Blows` lets a mod cut a part on its own terms. `Blows.aimed(victim, source)` gives the part a blow is aimed at, if any. `Blows.mayTakePart(victim, source)` says whether the blow may take a part at all: gore is on, no mod objects, the victim can be maimed, and it lost no part in the last 10 seconds.
- `Blows.cut(victim, source, part, chance)` is for a mod with its own chances, such as HeistCraft's gun limb rolls. It cuts the part off when the blow may take one, the part is still there and a roll lands under `chance`, from 0 to 1, times the body rule's `chance_scale`. A body rule with `only_when_staggered` still needs the stagger. It says whether the part came off. The mod picks the part, usually with `Blows.aimed`, which gives a random arm or leg for an explosion or any other hit with no one point of impact.
- `Blows.beheads(victim, source, taken)` rolls whether a killing blow takes the head, by the same rules as any other cut. It is false when the victim is still alive, the blow is not aimed at the head or the victim holds a totem of undying. `Blows.takesHead` is the same roll without the totem, for a victim the mod itself keeps from dying, so the totem is never used. Nightborn's vampires go down instead of dying. Call one of them once for each killing blow, from Fabric's `ALLOW_DEATH` event or later, and cut the head with `Bodies.sever`. It reads the blow through the `BLOW` event again. The test server's `GoreFixtures` shows it.
- `Hands`, `Crawling` and `LimbPenalties` say what a body can do:

| Call | What it says |
| --- | --- |
| `Hands.natural(entity)`, `Hands.mainArm(natural, body)` | The arm a body was made with as its main one, and the arm it fights with now |
| `Hands.armless(entity)` | Whether it has no arms |
| `Hands.wields(entity, stack or item)` | Whether it has the arms and legs to use that item |
| `Hands.grip`, `Hands.holdsOffHand` | Whether an armed mob should keep, draw or empty its hand, and whether it may hold something in the other. For a mob that picks its own weapons, such as Nightborn's hunters |
| `Crawling.crawls(entity)`, `Crawling.diesLow(entity)` | Whether it crawls, and whether it dies lying down |
| `LimbPenalties.aloft(entity)` | Whether it is off the ground, so it pays no leg costs |
| `LimbPenalties.meleeCooldown(entity, ticks)` | How long a mob waits between blows with the arms it has left, for a mod's own attack goal |

`LimbKind` groups the limbs into arms and legs, and lists them with the main one first.

`GoreClientEvents` lets a mod change what the client draws:

| Event | Use |
| --- | --- |
| `BODY_HIDDEN` | Hide a body's severed pieces, wound blood and blood trail |
| `PIECE_FATE` | Say whether a severed piece fades, the default, crumbles, or with `NONE` is not thrown at all, while the wound still bleeds and leaves its trail. Nightborn's vampire pieces crumble to ash, and a vampire in bat or mist form throws none |
| `CRUMBLING` | Draw a piece crumbling, at the spot it crumbles |
| `WOUND_LOOK` | Draw another texture on a lost part's stump. Nightborn's regrowing bone and flesh |
| `LIMBS` | Draw extra limb models on a body, through `LimbPass`. Nightborn's silver and regrowing limbs |
| `SIGN_TEXT` | Change the text on a lost part's sign. Nightborn's time left to regrow |
| `LEVEL_CHANGED` | Hear the player change their gore level, with the level before and after. Nightborn redraws its placed blood decor |

The module draws a column of signs on the HUD for bleeding and each lost part. A mod that draws its own sign column calls `GoreSigns.handOver()` and reads `GoreSigns.of(player)` instead.

A mod's client code also calls these directly:

| Code | Use |
| --- | --- |
| `SplatterLook.of`, `apply`, `tinted` and `redrawNeeded` | Nightborn's splatter model and settings screen |
| `GoreLevel.OPTION_KEY` and `TOOLTIP_KEY` | The gore option's name and tooltip in Nightborn's and HeistCraft's settings screens |
| `WoundedRigs`, `WoundLayer`, `LimbLayer`, `DrawScale` and `PieceScale` | Drawing lost parts on a mod's own models, below |

## Drawing Lost Parts On A Mod's Own Models

The module draws lost parts itself on players and on vanilla mobs built on the biped or illager model, such as zombies, husks, drowned, skeletons, piglins, vindicators, pillagers and evokers. It hides the lost part with its outer layer, its armour, what its hand holds and what its head wears, draws the stump with its wound, and throws the piece. Stumps and pieces are drawn with the mob's own texture and then each layer texture drawn with the mob's own model, so a villager's stump shows its robe and profession clothes. A layer drawn with a model of its own, such as the drowned's outer layer, the stray's overlay or a mod's layer with its own model, is left out, because its larger shell would not fit a stump. A baby biped, such as a baby zombie or baby piglin, gets stumps and pieces at its own size, shrunk the way the vanilla model shrinks a baby's head and body.

Mobs built on the villager model, such as villagers, witches and wandering traders, hold their arms crossed as one part. The module adds a separate right and left arm to that model, hidden while both arms are whole. When an arm is lost, the crossed arms are hidden and the other arm hangs and swings on its own. The item the mob held moves into the remaining hand, or drops with the arm as for any mob. A witch drinks with the potion at its mouth, and vanilla places it from the head and nose, not a hand, so the potion stays at its mouth while it has a head, even with both arms gone. Anything else a witch holds goes by its arms. A lost head also hides the villager's hat and nose and the witch's hat. A lost leg hides the leg under the robe, but the robe covers the stump, so the wound shows only as blood below it. A mod's renderer that builds `VillagerResemblingModel` from the vanilla villager layer gets the same arms.

A mod draws lost parts on its own GeckoLib model in four steps.

1. Add a client resource `assets/<namespace>/gb_gore/rig_body/<geo>.json`, named after the model's `geo/entity/<geo>.geo.json`. It maps the model's bones to body parts and says where the wounds sit. The module's own `player_wide.json` and `player_slim.json` are full examples.
2. In the renderer's `renderCubesOfBone`, draw a bone's cubes only when `WoundedRigs.drawsCubes(entity, geo, bone)` is true, so a lost part is not drawn. A renderer that walks the bones itself skips a bone's children when `WoundedRigs.drawsChildren(entity, geo, bone)` is false. A model that also draws fitted or regrowing limbs first asks `WoundedRigs.drawsLimb(geo, bone, stack, buffer, light, overlay)`, which draws the bone for the limb pass and returns true when it did. Nightborn's `HunterRenderer`, `VampireRenderer` and `PlayerRigRenderer` do both. Its `RestlessDeadRenderer` only uses `drawsCubes`.
3. Add a `WoundLayer` to the renderer for the stumps and wounds, and a `LimbLayer` for the fitted or regrowing limbs. Give the `LimbLayer` `WoundedRigs::limbs` to draw every [`LIMBS`](#hooks) pass.
4. A renderer that scales its model implements `DrawScale` and returns the scale as a `PieceScale`, so thrown pieces match the body.

```json
{
	"anchors": ["armor_head", "armor_right_arm"],
	"parts": {
		"right_arm": {
			"bone": "right_arm",
			"stump": "right_arm_stump",
			"wound": "right_arm_wound",
			"cut": "right_arm_cut"
		},
		"right_leg": {
			"bone": "right_leg",
			"stump": "right_leg_stump",
			"wound": "right_leg_wound",
			"cut": "right_leg_cut",
			"joints": ["right_shin"]
		}
	}
}
```

| Field | Meaning |
| --- | --- |
| `anchors` | Bones that only hold armour or items. They are never part of a thrown piece |
| `parts` | Each body part the model can lose, by its name: `head`, `right_arm`, `left_arm`, `right_leg` or `left_leg` |
| `bone` | The part's bone. It and its children are hidden when the part is lost, and thrown as the piece |
| `stump` | Optional. A bone drawn only when the part is lost, such as the stub left at the shoulder |
| `wound` | The bone drawn over the stump with the wound texture |
| `cut` | The bone at the piece's cut end, drawn with the wound texture |
| `limb` | Optional. The name of the matching bone in a `LIMBS` model, when it is not the part's name |
| `joints` | Optional. Other bones that belong to the part and hide with it, such as a shin |

## Gore Level

Each player picks how much gore they see: `full`, `reduced` or `off`. It changes only what that player's own screen draws, never what happens in the world, and it is never sent to the server. Reduced draws half the blood, dried and darker, and dried wounds. Off draws no blood and no severed pieces, and wraps each stump. When the level changes, blood already drawn is taken away if it would now look different, and severed pieces are taken away at off. Drops still falling when the level changes vanish without leaving a mark, so nothing drawn at the old level stays.

The level is kept in `config/gb_gore/client.json`. It is a client setting of the [`config`](config.md) module, `GoreConfig.LEVEL`, so its file is read, checked and repaired by that module's rules. Read or set it once the client has started, since a mod's old level is adopted then. A player sets it in game with `/gorelevel <full|reduced|off>`, or with `/goreclient display gore <full|reduced|off>` like any other client setting.

A mod with a settings screen on `config` passes `GoreConfig.SPEC` to it, as [Settings Of Other Modules](config.md#settings-of-other-modules) shows, and the level appears on it. A mod with a screen of its own reads and sets the level with `GoreOptions.level()` and `GoreOptions.set(level)`, labelled with the module's `gb_gore.client.gore` keys. A level that cannot be saved, for example in a read-only folder, is still used until the game closes.

## Settings

Each world keeps its gore settings in `<world>/gb_gore/gore-settings.json`:

| Setting | Default | Range | Meaning |
| --- | --- | --- | --- |
| `enabled` | `true` | | Whether any part can come off |
| `playersMaimed` | `true` | | Whether players can lose parts |
| `severChance` | 15 | 0 to 100 | Percent chance that a hit which could cut does |
| `strongBlow` | 15 | 1 to 100 | Percent of maximum health a hit must take to cut |
| `massiveBlow` | 50 | 1 to 100 | Percent of maximum health that makes any blow cut |
| `badlyHurt` | 35 | 0 to 100 | Percent of maximum health below which a body is open to cuts |
| `bleedSeconds` | 60 | 0 to 600 | Seconds a fresh wound bleeds |
| `bleedPulseSeconds` | 3 | 1 to 60 | Seconds between bleed pulses |

The file is read when the world opens, and values out of range are clamped. Operators (permission level 2) change it in game with `/gore settings get <setting>`, `set <setting> <value>` and `reset [setting]`, which apply at once and save the file. A mod's gametest runs the same command to set what it needs, such as `gore settings set severChance 100`. A file that cannot be read is kept as it is, and the defaults apply.

Operators also change bodies with `/gore body cut <targets> <part>` and `/gore body restore <targets>`.

## Moving A Mod Onto The Module

A mod that already saved bodies in its own attachment names it once at start up, with the attribute modifiers its lost parts added:

```java
GoreMigration.adoptBody(
	Identifier.of("nightborn", "body"),
	List.of(
		Identifier.of("nightborn", "lost_limb_speed"),
		Identifier.of("nightborn", "lost_limb_jump"),
		Identifier.of("nightborn", "lost_limb_attack_speed"),
		Identifier.of("nightborn", "lost_limb_reach"),
		Identifier.of("nightborn", "lost_limb_step")));
```

The mod stops registering that attachment itself in the same change, since adopting an id that is already registered fails at start up.

The module registers the old attachment with the same format for good, so entities in unvisited chunks still load. When an entity loads, its old body moves into the module's attachment, keeping each lost part, its bleeding, its open gash and its regrow data. When the entity already has a module body, that one is kept. The old modifiers are removed from the five limb cost attributes, and the module's own are applied. A Nightborn body saved before v0.5.0 has no gash and loads without one. Nightborn's `silver_leg` and `silver_arm` limb costs are named `replaced_leg` and `replaced_arm` here.

The module keeps each lost part's regrow data but never moves it on. Regrowth stays with the mod.

A mod that had gore settings in its own config file names the file, relative to the world folder, the JSON object that held them, and each old key with the module setting it fills:

```java
GoreMigration.adoptSettings(
	"nightborn/server-config.json",
	"dismemberment",
	Map.of(
		"enabled", "enabled",
		"playersMaimed", "playersMaimed",
		"severChance", "severChance",
		"strongBlow", "strongBlow",
		"massiveBlow", "massiveBlow",
		"badlyHurt", "badlyHurt",
		"humanBleedSeconds", "bleedSeconds",
		"bleedPulseSeconds", "bleedPulseSeconds"));
```

When the world has no gore settings file, the module reads every adopted file once, writes what it found, and uses that from then on.

A mod that had its own client gore setting names the file, relative to the config folder, and its key. The module reads it once, when the player has no gore level file:

```java
GoreMigration.adoptClientLevel("nightborn/client-state.json", "gore");
```

The migration gametests load entities saved with Nightborn v0.4.0's and v0.5.0's body fields. They use the test server's own attachment and modifiers in place of Nightborn's, since Nightborn's are not in the test server.
