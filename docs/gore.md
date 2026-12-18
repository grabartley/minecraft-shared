# Gore

The `gore` module (mod id `grahambartley_gore`) runs lost limbs, bleeding, wounds, crawling and blood in our mods. It keeps each body's state, works out which part a hit lands on, cuts parts off, bleeds the body, slows it down for what it lost, makes a legless body crawl, and draws wounds, severed pieces and blood on the client.

Which mobs can lose parts is each mod's data. The module ships none, so a mod that adds no body rules only maims players.

The test server's fixtures are worked examples: body rules for zombies, husks, zombie villagers, vindicators, evokers and piglin brutes in `test-server/src/main/resources/data/minecraft/grahambartley_gore/body_rule/`, and a migration fixture in the test server's own namespace.

## Adding Gore To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. The module draws with GeckoLib 4.7 or newer and does not nest it. The mod depends on GeckoLib itself, as Nightborn and HeistCraft already do.
3. Add a [body rule](#body-rules) for each mob type that can lose parts.
4. Add the mod's weapons, projectiles and damage types to the module's [tags](#tags) where the defaults do not cover them.
5. Add any [hooks](#hooks) the mod needs.
6. A mod that already had gore adds the steps in [Moving A Mod Onto The Module](#moving-a-mod-onto-the-module).
7. The module ships its own lines in 7 languages. A mod rewords any of them by adding the same keys to its own `assets/grahambartley_gore/lang/` files.

## What Happens To A Body

Each living entity can carry a body, the `grahambartley_gore:body` attachment. It is saved with the entity and synced to every client. A body records each lost part, when it was lost, how long its wound bleeds, and an open gash. A part is whole, missing, or replaced by a fitted limb such as Nightborn's silver limb.

### Losing A Part

Every hit that does damage is read as a blow. A hit cuts a part off when all of these hold:

- Gore is on, and the victim can be maimed: a player when `playersMaimed` is on (and, when the attacker is a player, only with PvP on), or a mob whose body rule says `maimable`.
- The blow cuts: it is severing, or it took at least `massiveBlow` percent of the victim's maximum health. A blow that is barred never cuts.
- The blow took at least `strongBlow` percent of the victim's maximum health.
- The victim is open to it: staggered, or below `badlyHurt` percent of its maximum health. A body rule with `only_when_staggered` needs the stagger.
- No part came off the victim in the last 10 seconds.
- A roll lands under `severChance` percent, times the body rule's `chance_scale`.

A blow is severing when the attacker's [cutting](#body-rules) allows it, or when its damage type is in `grahambartley_gore:severing`. It is barred when its damage type is in `grahambartley_gore:never_severs`, when the projectile is in `grahambartley_gore:never_severing_shots`, when a player hits with an empty hand, when nothing struck it and it was no explosion, or when the attacker cuts only `marked` blows and this one is not.

Where the hit landed picks the part:

| Hit | Part |
| --- | --- |
| A player's melee hit | Where the player was looking, through the body's [zones](#body-zones) |
| A projectile | Where it entered the body |
| A mob's melee hit | A part picked by the zones' `mob_weights` |
| An explosion or any other indirect hit | Any limb |

A normal hit only ever takes an arm or a leg. The head comes off only when a mod cuts it, for example on a killing blow, with `SeverRules.beheads` and `SeverRules.headOff`.

A part that comes off sprays blood, throws the piece, plays a cut sound and opens a wound. Cutting off a replaced part does none of that and opens no wound.

### Bleeding

A fresh wound bleeds for `bleedSeconds`, losing 1 health every `bleedPulseSeconds`. Bleeding never takes a body below 2 health, so it weakens but does not kill on its own. A player stops the bleeding by using an item in `grahambartley_gore:sears_wounds` (a torch, a soul torch or flint and steel), which costs up to 2 health, never below 1, and one point of the item's durability.

Entity types in `grahambartley_gore:bloodless` never bleed or spray blood. By default these are skeletons, armour stands, the wither, iron and snow golems, blazes, breezes, slimes, magma cubes, vexes, allays and shulkers.

### Limb Costs

Lost parts cost the body speed, jump, attack speed, reach and step height, through five attribute modifiers, `grahambartley_gore:lost_limb_speed`, `_jump`, `_attack_speed`, `_reach` and `_step`. The costs come from the [limb costs](#limb-costs) data. A body that is flying with an elytra, or that a mod says is aloft, pays no leg costs.

A lost arm drops what its hand held. A mob drops it only when it could drop that item on death, so a mob's spawn gear is not handed out. A player who loses the main arm moves the off hand's item into the main hand and fights with the other arm. A body with one arm holds nothing in its off hand: a player's off hand item goes back to the inventory, or to the ground when there is no room. A body cannot use an item in `grahambartley_gore:two_handed` (a bow or crossbow by default) unless it has both arms and at least one leg. Eating and drinking still work. A mob with no arms cannot attack, unless its body rule says `bites_without_arms` and it still has a head.

### Crawling

A body with no legs crawls: it lies low, at most 0.6 blocks tall, and cannot sprint. It stands again when it is whole and has room. A crawling body cannot ride a living mount. A body that is aloft does not crawl.

## Data Files

Data packs hold three kinds of file, each read from `data/<namespace>/grahambartley_gore/<folder>/<name>.json`. All three are synced to clients.

### Body Rules

A body rule says whether a mob type can lose parts and how it cuts others. Its id is the entity type's id, so a rule for zombies is `data/minecraft/grahambartley_gore/body_rule/zombie.json`. An entity type with no rule cannot be maimed and cuts with its weapon. A rule that names no entity type is logged at start up and ignored.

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
| `chance_scale` | `1` | Multiplier on `severChance`, from 0 to 1 |
| `cutting` | `weapon` | How this mob's own blows cut: `weapon` (melee with an item in `grahambartley_gore:severing_weapons`), `all` (any melee blow) or `marked` (only blows whose damage type is in `grahambartley_gore:severing`, and nothing else ever cuts) |
| `bites_without_arms` | `false` | The mob still attacks with no arms while it has a head |
| `stands_when_maimed` | `false` | Carried for mods that make maimed mobs flee, to say this one stands and fights |

A mob that cannot be maimed takes none of `only_when_staggered`, `chance_scale` or `stands_when_maimed`.

### Body Zones

`grahambartley_gore:humanoid` in `body_zones` sets where on a body each part sits, as shares of the body's height and half width. The module ships it with these values.

| Field | Default | Meaning |
| --- | --- | --- |
| `head` | `0.25` | The top share of the body that is the head |
| `hip` | `0.375` | The bottom share that is the legs |
| `trunk` | `0.5` | The share of the half width, from the middle, that is the trunk. Outside it are the arms |
| `mob_weights` | head 1, arms 5, legs 4 | The weight of each part when a mob's melee hit picks one |

`head` and `hip` must add up to less than 1, `trunk` must be below 1, and at least one limb needs a weight above 0.

### Limb Costs

`grahambartley_gore:humanoid` in `limb_costs` sets what each loss costs. Each loss can set `movement_speed`, `jump_strength`, `attack_speed` and `reach` as a share from -1 to 0, `step_height` in blocks from 0 to 1, and `sprint` (false stops sprinting). Costs add up, and no share goes below -1.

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
| item `grahambartley_gore:severing_weapons` | `#minecraft:swords`, `#minecraft:axes` | Weapons that cut for a body whose cutting is `weapon` |
| item `grahambartley_gore:sears_wounds` | torch, soul torch, flint and steel | Items that stop bleeding |
| item `grahambartley_gore:two_handed` | bow, crossbow | Items that need both arms and a leg |
| damage type `grahambartley_gore:severing` | none | Blows that always cut |
| damage type `grahambartley_gore:never_severs` | the module's bleeding and searing, `#minecraft:is_fire`, `#minecraft:is_fall` | Blows that never cut |
| damage type `grahambartley_gore:weapon_blows` | `minecraft:player_attack`, `minecraft:mob_attack` | Damage types that count as melee |
| entity type `grahambartley_gore:shots` | `grahambartley_guns:bullet` when the guns module is loaded | Projectiles whose hit sprays blood from where they entered |
| entity type `grahambartley_gore:never_severing_shots` | `grahambartley_guns:bullet` when the guns module is loaded | Projectiles that never cut |
| entity type `grahambartley_gore:bloodless` | see [Bleeding](#bleeding) | Bodies that never bleed or spray |

The module adds its bleeding and searing damage types to the vanilla tags that let them pass armour, shields, enchantments, effects, resistance and the hurt cooldown, and that stop knockback.

## Hooks

`GoreEvents` lets a mod change what the module does on the server:

| Event | Use |
| --- | --- |
| `STAGGERED` | Say a body is staggered, so it can lose parts before it is badly hurt. Nightborn's held and stunned bodies |
| `BLOW` | Change how a blow reads: severing, barred, or a shot. Nightborn's hunting knife, bite and stake. It runs once for each hit that does damage |
| `BLEEDS` | Say a body bleeds or not, over the `bloodless` tag. A vampire always bleeds |
| `BLEED_TICKS` | Change how long a new wound bleeds. A vampire's wound bleeds for 20 seconds |
| `BLEED_PULSE` | Handle a bleed pulse instead of the health loss. A vampire loses blood instead |
| `ALOFT` | Say a body is off the ground, so it pays no leg costs and does not crawl. Nightborn's bat and mist forms, and levitation |
| `CUT` | Hear each part that comes off, with the body before and after and whether the part was replaced. Nightborn's flee choice, silver limb shedding and regrowth |
| `SPRAY` | Choose the blood a hit sprays. By default a projectile in `grahambartley_gore:shots` sprays `Spray.SHOT` and nothing else sprays on a plain hit. Nightborn's bite, stake and silver sprays, and HeistCraft's pellet scatter |

A mod also calls the module directly:

- `Bodies.state`, `missing`, `sever`, `restore`, `heal` and `keep` read and change a body. `Bodies.sever` runs everything a cut does, so a mod's own cuts, such as a beheading, look and play the same.
- `Wounds.gash`, `closeGash`, `close` and `bleeding` open and close wounds.
- `Sprays.spray(entity, spray, yaw, entryShare)` sends a burst of blood to every client that can see the entity. A `Spray` is a number of drops, a height, a speed, a spread, whether it sprays all around, and a number of pools. `Spray.SEVER`, `Spray.SHOT` and `Spray.SCATTER` are the module's own.
- `SeverRules` and `BlowAim` work out whether a blow cuts and which part it aims at, so a mod can cut a part on its own terms, such as Nightborn's beheading on a killing blow or HeistCraft's gun limb rolls.
- `LimbPenalties.cost`, `apply` and `aloft`, `HandRules` and `Crawling` say what a body can do.

`GoreClientEvents` lets a mod change what the client draws:

| Event | Use |
| --- | --- |
| `BODY_HIDDEN` | Hide a body's severed pieces, wounds and blood. Nightborn's bat and mist forms |
| `PIECE_FATE` | Say whether a severed piece fades, the default, or crumbles. Nightborn's vampire pieces crumble to ash |
| `CRUMBLING` | Draw a piece crumbling, at the spot it crumbles |
| `WOUND_LOOK` | Draw another texture on a lost part's stump. Nightborn's regrowing bone and flesh |
| `LIMBS` | Draw extra limb models on a body, through `LimbPass`. Nightborn's silver and regrowing limbs |
| `SIGN_TEXT` | Change the text on a lost part's sign. Nightborn's time left to regrow |

The module draws a column of signs on the HUD for bleeding and each lost part. A mod that draws its own sign column calls `GoreSigns.handOver()` and reads `GoreSigns.of(player)` instead.

## Gore Level

Each player picks how much gore they see: `full`, `reduced` or `off`. It changes only what that player's own screen draws, never what happens in the world, and it is never sent to the server. Reduced draws half the blood, dried and darker, and dried wounds. Off draws no blood and no severed pieces, and wraps each stump.

The level is kept in `config/grahambartley_gore/client.json`. A player sets it with the client command `/gorelevel <full|reduced|off>`. A mod's settings screen reads and sets it with `GoreOptions.level()` and `GoreOptions.set(level)`, labelled with the module's `grahambartley_gore.client.gore` keys.

## Settings

Each world keeps its gore settings in `<world>/grahambartley_gore/gore-settings.json`:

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

The file is read when the world opens, and values out of range are clamped. Operators (permission level 2) change it in game with `/gore settings get <setting>`, `set <setting> <value>` and `reset [setting]`, which apply at once and save the file. A file that cannot be read is kept as it is, and the defaults apply.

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

The module registers the old attachment with the same format for good, so entities in unvisited chunks still load. When an entity loads, its old body moves into the module's attachment, keeping each lost part, its bleeding, its open gash and its regrow data. When the entity already has a module body, that one is kept. The old modifiers are removed and the module's own are applied. A Nightborn body saved before v0.5.0 has no gash and loads without one. Nightborn's `silver_leg` and `silver_arm` limb costs are named `replaced_leg` and `replaced_arm` here.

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
