# Skills

The `skills` module (mod id `gb_skills`) runs skill trees and powers on the server and shows them on [a screen](#the-skill-screen). It reads trees, branches and skills from data files, gives players experience and points, decides who may learn what, applies what a learned skill does, and saves it all. A skill can also be a [power](#powers), used with a key from a bar. What a mod's skills are, how players earn experience and any rules of its own stay in the mod.

Mods import only from `com.grahambartley.shared.skills.api` and, in client code, `com.grahambartley.shared.skills.client.api`. Every other package is internal and can change in any release.

## Adding It To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Nest the [`controls`](controls.md) and [`animation`](animation.md) modules too, at the same version, and depend on GeckoLib, which `animation` needs. Skills registers its keys through one and plays its clips through the other.
3. [Register a pool](#pools) for each set of points a player has.
4. [Write the data files](#data-files) for the trees, branches and skills.
5. [Pay experience](#experience-and-points), [let players learn](#learning) and [read what they own](#what-a-player-owns).
6. [Add powers](#powers), if the mod has any.
7. [Give the pool a tab](#the-skill-screen) on the skill screen.

## A Worked Example

This is a whole tree for a mod called `my_mod`: one pool, one tree, one branch and a skill with two ranks.

```java
public final class MySkills implements ModInitializer {

	public static final SkillPool POOL =
		SkillPool.builder(Identifier.of("my_mod", "scout"), new PointCurve(100, 5.0))
			.capped()
			.enabledWhen(player -> MySettings.skillsOn())
			.register();

	private static final Identifier QUIET_STEPS = Identifier.of("my_mod", "quiet_steps");

	@Override
	public void onInitialize() {
		SkillConditions.register(
			Identifier.of("my_mod", "is_experienced"), player -> player.experienceLevel >= 5);
		CommandRegistrationCallback.EVENT.register(
			(dispatcher, access, environment) ->
				dispatcher.register(SkillCommands.add(CommandManager.literal("scout"), POOL)));
		SkillEvents.POINTS_EARNED.register(
			(player, pool, points) -> {
				if (pool == POOL) {
					player.sendMessage(Text.translatable("my_mod.point_earned", points));
				}
			});
	}

	public static void foundACamp(ServerPlayerEntity player) {
		PlayerSkills.addExperience(player, POOL, 25);
	}

	public static double noise(PlayerEntity player) {
		return 1.0 - PlayerSkills.value(player, QUIET_STEPS);
	}
}
```

`data/my_mod/gb_skills/tree/scout.json`:

```json
{
	"pool": "my_mod:scout",
	"condition": "my_mod:is_experienced"
}
```

`data/my_mod/gb_skills/branch/stealth.json`:

```json
{
	"tree": "my_mod:scout"
}
```

`data/my_mod/gb_skills/skill/stealth/soft_step.json`:

```json
{
	"branch": "my_mod:stealth",
	"icon": "my_mod:textures/gui/skill/soft_step.png",
	"column": 0,
	"row": 0,
	"ranks": [
		{ "cost": 1, "values": { "my_mod:quiet_steps": 0.25 } },
		{
			"cost": 2,
			"values": { "my_mod:quiet_steps": 0.5 },
			"attributes": [
				{
					"attribute": "minecraft:generic.movement_speed",
					"amount": 0.05,
					"operation": "add_multiplied_base"
				}
			]
		}
	]
}
```

The condition reads the player's experience level because the game sends that to the client too. See [Rules That Run On Both Sides](#rules-that-run-on-both-sides).

The mod's client asks for the first rank with `SkillRequests.learn(Identifier.of("my_mod", "stealth/soft_step"), 1)`.

## Pools

A pool is one count of experience, points and learned skills. Trees that name the same pool share its points, and a mod whose trees each need their own points registers a pool for each. Register pools when the mod starts, on both sides.

`SkillPool.builder(id, curve)` takes a `PointCurve(first, rise)`: the experience the first point costs, and the percent each later one costs more. The cost of the next point is `round(first * (1 + rise / 100) ^ earned)`, and at least 1. To read the numbers from a setting, pass a function from the player to a `PointCurve` instead.

| Builder method | What it does |
| --- | --- |
| `enabledWhen(player -> ...)` | Turns the pool off for a player while the condition is false. See [Switching Off](#switching-off) |
| `capped()` | Stops paying experience to a player who has enough points for every rank left in the pool. Trees that are closed to the player count, and branches with `learnable` set to false do not |
| `check(attempt -> ...)` | Adds a rule of the mod's own to learning. See [Learning](#learning) |
| `powerCheck(check)`, `powerCost(cost)` | Add a rule or a price to using powers. See [Using A Power](#using-a-power) |
| `cooldownCut(value)`, `cooldownCut(cut)` | Shorten cooldowns. See [Cooldowns](#cooldowns) |
| `barOrder(slots...)` | The order in which learned powers fill the bar. See [The Power Bar](#the-power-bar) |
| `revision(number)` | The version of the pool's trees. When a player joins with progress from a lower one, they forget every skill and get the points back. Raise it when a change to the data would leave players with skills that no longer make sense |
| `register()` | Registers the pool. An id can only be registered once |

`SkillPool.find(id)` and `SkillPool.all()` return registered pools.

## Data Files

Trees, branches and skills are data pack files, sent to every client that joins. A file's id is its namespace and its path under the folder, so `skill/stealth/soft_step.json` in `my_mod` is `my_mod:stealth/soft_step`.

A tree, in `data/<namespace>/gb_skills/tree/`:

| Field | What it is |
| --- | --- |
| `pool` | The pool its skills are paid from |
| `condition` | Optional. A condition the player must meet to learn from the tree and for its skills to work. The mod registers it with `SkillConditions.register`, on both sides |
| `extra` | Optional. The mod's own data |

A branch, in `data/<namespace>/gb_skills/branch/`:

| Field | What it is |
| --- | --- |
| `tree` | The tree it belongs to |
| `order` | Optional, 0 by default. Lower branches come first |
| `emblem` | Optional. An icon for the branch on [the skill screen](#the-skill-screen) |
| `learnable` | Optional, true by default. When false, players cannot learn its skills, but ones they already own keep working |
| `extra` | Optional. The mod's own data |

A skill, in `data/<namespace>/gb_skills/skill/`:

| Field | What it is |
| --- | --- |
| `branch` | The branch it belongs to |
| `icon` | Its icon |
| `column`, `row` | Its place in the branch, each from 0 to 31. A skill's column is one more than the deepest skill it needs in its own branch, or 0 if it needs none there |
| `requires` | Optional. The skills it needs, from any branch of the same tree |
| `ranks` | 1 to 3 ranks |
| `power` | Optional. Makes the skill a [power](#fields-of-a-power) |
| `extra` | Optional. The mod's own data |

An icon or emblem is a texture when it ends in `.png`, such as `my_mod:textures/gui/skill/dash.png`, and a GUI sprite otherwise. Both are drawn 16 by 16.

A rank:

| Field | What it is |
| --- | --- |
| `cost` | Its price in points, from 0 to 1000 |
| `values` | Optional. Named numbers the mod reads |
| `attributes` | Optional. Attribute modifiers, each with an `attribute`, an `amount` and an `operation`, which is `add_value` by default |
| `extra` | Optional. The mod's own data |

A rank replaces the one before it, so each rank gives its full numbers and not what it adds.

### Data Of The Mod's Own

`extra` is a map from an id to anything. The mod makes a `DataKey` with its own codec and reads it back:

```java
public static final DataKey<Integer> STAGE =
	DataKey.of(Identifier.of("my_mod", "stage"), Codec.INT);

int stage = skill.extra().get(STAGE).orElse(0);
```

```json
"extra": { "my_mod:stage": 2 }
```

A value its codec cannot read in full is logged and returned as empty.

Its type in code is `ExtraData`: `ids()` and `has(key)` say what is there, and `with(key, value)`, `without(key)` and `withMissingFrom(other)` return a changed copy.

### Reading And Checking The Data

`SkillData.of(world)` returns everything that is loaded: `trees()`, `branches()` and `skills()` in the order to show them, `tree(id)`, `branch(id)` and `skill(id)` for one, and `branchOf(skill)` and `treeOf(skill)`. `isTreeComplete(tree, progress)` says whether the player has every skill of a tree at its last rank, where `progress` is theirs in the tree's pool. Skills in a branch that is not learnable do not count, and a tree with nothing to learn is never complete. `SkillData.of(trees, branches, skills)` builds the same from three maps, for a unit test. `tree.isOpenTo(player)` says whether the player meets the tree's condition, and `SkillConditions.test(id, player)` asks any condition. A condition nobody registered is never met, and `SkillConditions.isRegistered(id)` says if it was.

When the server starts and on `/reload`, the module logs an error for each of these:

- a pool, condition, tree, branch or needed skill that does not exist
- a skill that needs itself, skills that need each other in a loop, or a need from another tree
- two skills in one place, or a skill in the wrong column
- a line between two skills that touches a skill or a line it is not joined to

The skills are still loaded. `SkillData.of(world).problems()` returns the same list, so a mod's [gametest](gametest.md) can assert that it is empty. A file the game cannot read at all, such as one with an attribute that does not exist, stops the world from loading, as it does for the game's own data. The game reads these files only when a world opens, so a changed file needs a restart and not just `/reload`.

## Experience And Points

`PlayerSkills` holds everything a mod does with a player. These run on the server:

| Method | What it does |
| --- | --- |
| `addExperience(player, pool, amount)` | Pays experience and returns how many points it earned. What is left over counts towards the next point |
| `gainExperience(player, pool, amount)` | Does the same and returns an `ExperienceGain`: `points()` earned and the experience `kept()`. A player who fills a capped pool keeps less than was paid, so a message about the pay should show `kept()` |
| `givePoints(player, pool, points)` | Gives points without making the next earned point cost more |
| `takePoints(player, pool, points)` | Takes points away, free ones first. If there are not enough, the newest skills are forgotten until there are. A player who is halfway to the next point stays halfway. Returns the ranks that were forgotten |
| `forgetAll(player, pool)` | Forgets every skill and gives back the points paid for them |
| `clear(player, pool)` | Removes everything the player has in the pool, points, experience, skills, bar and notes. Returns the ranks that were forgotten |
| `update(player, pool, progress -> ...)` | Changes saved progress directly, for anything the others do not cover. It sends no events and always keeps the saved revision |

`SkillCommands.add(command, pool)` adds two commands for permission level 2 under a command of the mod's own: `points <player> <amount>` gives points, and `reset <player>` makes a player forget every skill and gives the points back.

## Learning

[The skill screen](#the-skill-screen) asks for the skill the player clicks, and any other client code can with `SkillRequests.learn(skill, rank)`. The server decides. It refuses, for the first of these reasons that fits, and shows the reason above the player's hotbar:

| `LearnRefusal` | When |
| --- | --- |
| `UNKNOWN_SKILL` | The skill does not exist or players cannot learn from its branch |
| `SWITCHED_OFF` | The pool is switched off |
| `TREE_CLOSED` | The player does not meet the tree's condition |
| `ALREADY_LEARNED` | The player has this rank |
| `NEEDS_RANK_BEFORE` | The player does not have the rank before |
| `NEEDS_SKILL` | The player lacks a skill it needs |
| The mod's own | A check on the pool refused |
| `TOO_FEW_POINTS` | The player cannot pay for it |

`PlayerSkills.learn(player, skill)` learns the next rank from server code by the same rules, and returns the refusal if there is one. `PlayerSkills.refusal(player, skill)` only asks, and works on the client too.

A mod adds a rule with `check` on the pool. It gets a `LearnAttempt` with the player, the pool, their progress, the skill, its branch and the rank:

```java
public static final LearnRefusal NEEDS_STAGE =
	new LearnRefusal(Identifier.of("my_mod", "needs_stage"));

builder.check(
	attempt ->
		attempt.skill().extra().get(STAGE).orElse(0) > stageOf(attempt.player())
			? Optional.of(NEEDS_STAGE)
			: Optional.empty());
```

A refusal's text is the translation key `skill_refusal.<namespace>.<path>`, here `skill_refusal.my_mod.needs_stage`. `text()` returns it.

A mod that charges something else as well, such as health, checks for it here and takes it when `SkillEvents.SKILL_LEARNED` fires.

## What A Player Owns

These work on both sides. A client knows only its own player's progress.

| Method | What it returns |
| --- | --- |
| `value(player, id)` | The total of a named number over the skills that work now, or 0 |
| `values(player, id)` | The number from each of those skills, for a mod that wants to multiply them or take the highest |
| `active(player, skill)` | The rank of one skill, if the player owns it and it works now |
| `active(player)` | Every skill that works now, with its rank |
| `progress(player, pool)` | Everything saved: `earned()`, `given()`, `free()` and `spent()` points, `experience()` towards the next one, `learned()` with what each rank cost, `rank(skill)`, `ranks()` and `owns(skill)` |

Attribute modifiers are put on and taken off by the module. A player who comes back from the End keeps the health they had, and one who died comes back with full health, with extra health from skills counted. They are saved with the player, so a server that removes the module should first switch the pools off and have its players join once.

Progress is kept through death, leaving, changing dimension and restarting. A learned skill whose data file is gone does nothing and is still saved, so it works again when the file is back.

A mod can save notes of its own beside a pool's progress, with the same `DataKey` it uses for `extra`:

```java
PlayerSkills.update(player, POOL, progress -> progress.withNote(CHOSEN_PATH, path));
```

Notes are kept when skills are forgotten. `notes()` returns them as `ExtraData`.

Progress also holds the pool's [power bar](#the-power-bar).

Each `with` method on progress returns a changed copy too. Earned and given points are each kept from 0 to `PoolProgress.MAX_POINTS`, which is 100,000.

## Powers

A power is a skill the player uses with a key, from a bar of five slots. A skill is a power when its file has a `power`. The module checks each use on the server, runs the cooldown, plays the clip and sounds, and draws the bar. The mod says what the power does.

### A Power From Start To End

This power pushes the player forward and costs one experience level. The mod registers a kind of effect, with an id and a codec for its numbers, before the data files are read. Registering it from the mod's entrypoint, on both sides, is early enough. Java only runs the line that registers `TYPE` once something uses the class, so the entrypoint calls `Dash.register()`.

```java
public record Dash(double strength) implements PowerEffect {

	public static final PowerEffectType<Dash> TYPE =
		PowerEffectType.register(
			Identifier.of("my_mod", "dash"),
			RecordCodecBuilder.mapCodec(
				instance ->
					instance
						.group(Codec.DOUBLE.fieldOf("strength").forGetter(Dash::strength))
						.apply(instance, Dash::new)));

	public static void register() {}

	private static final PowerRefusal IN_WATER =
		new PowerRefusal(Identifier.of("my_mod", "in_water"));

	@Override
	public PowerEffectType<?> type() {
		return TYPE;
	}

	@Override
	public PowerAim aim(PowerUse use) {
		LivingEntity user = use.user();
		if (user.isTouchingWater()) {
			return PowerAim.refused(IN_WATER);
		}
		return PowerAim.ready(
			() -> {
				user.addVelocity(user.getRotationVector().multiply(strength));
				user.velocityModified = true;
			});
	}
}
```

`data/my_mod/gb_skills/skill/stealth/dash.json`:

```json
{
	"branch": "my_mod:stealth",
	"icon": "my_mod:textures/gui/skill/dash.png",
	"column": 0,
	"row": 1,
	"ranks": [{ "cost": 1 }],
	"power": {
		"cooldown_ticks": 100,
		"clip": "my_mod:powers#dash",
		"sound": { "id": "minecraft:entity.breeze.jump", "volume": 0.8 },
		"effects": [{ "type": "my_mod:dash", "strength": 1.2 }]
	}
}
```

The cost is a rule on the pool:

```java
private static final PowerRefusal TOO_FEW_LEVELS =
	new PowerRefusal(Identifier.of("my_mod", "too_few_levels"));

SkillPool.builder(Identifier.of("my_mod", "scout"), new PointCurve(100, 5.0))
	.powerCost(
		new PowerCost() {
			@Override
			public Optional<PowerRefusal> check(ServerPlayerEntity player, PowerUse use) {
				return player.experienceLevel >= 1 ? Optional.empty() : Optional.of(TOO_FEW_LEVELS);
			}

			@Override
			public void take(ServerPlayerEntity player, PowerUse use) {
				player.addExperienceLevels(-1);
			}
		})
	.register();
```

A player who learns `my_mod:stealth/dash` finds it on their bar, and its key uses it. The refusals need the translations `power_refusal.my_mod.in_water` and `power_refusal.my_mod.too_few_levels`.

### Fields Of A Power

| Field | What it is |
| --- | --- |
| `effects` | 1 to 8 effects. Each has the `type` the mod registered and that type's own fields |
| `cooldown_ticks` | Optional, 0 by default |
| `clip` | Optional. The [clip](animation.md#clip-files) the user plays |
| `sound` | Optional. Played where the user stands, for everyone in range. Either an id, or an `id` with a `volume` (0 to 4, 1 by default), a `pitch` (0.5 to 2, 1 by default) and a `pitch_spread` (0 to 0.5, 0.1 by default), which is how far each play may move from the pitch |
| `last_ticks` | Optional. Makes it a [lasting power](#lasting-powers) |
| `end_sound` | Optional. Played when a lasting power ends, but not when the user leaves or starts it over after its cooldown |
| `cast_ticks` | Optional. Makes the effect come [at the end of the clip](#an-effect-at-the-end-of-the-clip) |
| `choice_ticks` | Optional, 200 by default. How long a [first use](#powers-that-need-two-uses) is held |
| `cue` | Optional. A [cue](#cues) to run on the user's client |
| `extra` | Optional. The [mod's own data](#data-of-the-mods-own), such as a price in blood |

Every number of ticks is from 0 to 72,000, and `choice_ticks` is at least 1. An effect with an unknown `type` or a field its codec refuses stops the world from loading, as any data file the game cannot read does. The module also logs an error for a power with `cast_ticks` and no `clip`, or an `end_sound` and no `last_ticks`.

### Effects

`aim` is asked first and must change nothing. It returns one of these:

| `PowerAim` | What it means |
| --- | --- |
| `ready(effect)` | The power can be used, and this is what it does |
| `at(target, otherwise, effect)` | Ready on the target if there is one, and refused for the reason in `otherwise` if not |
| `refused(reason)` | It cannot be used now |
| `choose(choice, prompt)` | This use picked something, and the power needs another. See [Powers That Need Two Uses](#powers-that-need-two-uses) |

When a power has several effects, all of them must be ready before any runs. If one is refused, none do.

`PowerUse` tells the effect about the use: the `user()`, the `skillId()`, the `power()`, and the `heading()`, which is the way the player was walking when they pressed the key, for a dash that can go sideways.

The user is any living entity, so a mod can run an effect for a mob: `effect.aim(PowerUse.by(mob, skillId, power))`, then `run()` on the result when `isReady()`. `withChoice` gives it the first choice of a two-use power. Checks, costs, cooldowns, clips and sounds are for players only, so the mod does those for its mobs. `power.effect(Dash.class)` returns the effect of one kind, to read its numbers.

### Using A Power

The client sends the page and the slot. The server refuses, for the first of these reasons that fits. Nothing happens then: no cost is taken and no cooldown starts, and the reason is shown above the player's hotbar.

| `PowerRefusal` | When |
| --- | --- |
| `UNKNOWN_SLOT` | There is no such slot |
| `NOT_ON_BAR` | The player has no power that works on that slot |
| `NO_POWER` | The player does not own the power, or it is switched off |
| `SPECTATOR`, `DEAD` | The player is a spectator or dead |
| `BUSY` | The player is still in the clip of a power, this one or another |
| `COOLING_DOWN` | The power is cooling down |
| The mod's own | A check or cost on the pool refused. They are asked in the order they were added |
| The effect's own | `aim` refused |

`powerCheck` on the pool adds a check, and `powerCost` adds a check with a `take`, which runs only when the power is used. Both get the player and the `PowerUse`. A refusal's text is the translation key `power_refusal.<namespace>.<path>`.

`freeWhen` on the pool makes powers free for as long as its condition holds, for each power on its own, such as for a minute after a reward. A free power ignores the cooldown that is running, starts none and takes no cost. The other checks still apply:

```java
.freeWhen((player, skill) -> player.getAttachedOrElse(FREE_POWERS, Set.of()).contains(skill))
```

The client asks it too, to leave out the cooldown on the bar, so it follows the [rules for both sides](#rules-that-run-on-both-sides).

`PlayerPowers.use(player, skill)` uses a power from server code by the same rules, whether or not it is on the bar, and returns the refusal if there is one. `SkillEvents.POWER_USED` fires after each use.

### Cooldowns

A cooldown runs in game time. It goes on while the player is dead or away, and it is saved.

`cooldownCut` on the pool shortens cooldowns. Give it the id of a value, and each skill that has the value cuts by that share, so 0.25 takes a quarter off. Or give it a function that returns the shares, for a cut that depends on something else. All cuts to one cooldown multiply together, so two of 0.5 leave a quarter, and they never take away more than 80%.

These are in `PlayerPowers`. The first works on both sides and the others on the server:

| Method | What it does |
| --- | --- |
| `cooldownTicks(player, skill)` | The ticks left, or 0 |
| `startCooldown(player, skill, ticks)` | Starts a cooldown of that length, with no cuts. 0 ends the one that is running |
| `clearCooldowns(player)` | Ends every cooldown |

### Lasting Powers

A power with `last_ticks` starts with its effects and ends by itself when the time is up. When it ends, the module calls `ended(user, why)` on each effect, and the effect undoes what it did:

| `PowerEnd` | When |
| --- | --- |
| `TIME` | Its time is up |
| `DEATH` | The user died |
| `LEFT` | The user left the server, or the server stopped |
| `ASKED` | The mod called `PlayerPowers.end(player, skill)` |
| `USED_AGAIN` | The user used it again after its cooldown, so it starts over |
| `LOST` | The user forgot the skill, or it was switched off |

`isLasting(player, skill)` and `lastingTicks(player, skill)` work on both sides. `setLastingTicks(player, skill, ticks)` changes how long is left, on the server.

A player who comes back from the End is a new entity in the game. The power goes on. Once the new entity has had its first tick, which resets things such as being invisible, the module calls `carriedOver(user)` on each effect, so an effect that set something on the entity itself, such as making it invisible, sets it again there.

An effect can give a second press a meaning of its own while the power cools down, such as leaving a form early. `again(use)` is asked before the cooldown and the pool's checks. When it returns an aim, that press does only what the aim says, with no cost and no cooldown:

```java
@Override
public Optional<PowerAim> again(PowerUse use) {
	return use.user() instanceof ServerPlayerEntity player
			&& PlayerPowers.isLasting(player, use.skillId())
		? Optional.of(PowerAim.ready(() -> PlayerPowers.end(player, use.skillId())))
		: Optional.empty();
}
```

### Powers That Need Two Uses

Some powers pick one thing and then another, such as a person and then a place. On the first use the effect returns `PowerAim.choose(person, prompt)`, and the prompt is shown to the player. On the second, `use.choice(LivingEntity.class)` holds the person:

```java
@Override
public PowerAim aim(PowerUse use) {
	return use.choice(LivingEntity.class)
		.map(person -> PowerAim.at(placeSeenBy(use.user()), NO_PLACE, place -> send(person, place)))
		.orElseGet(
			() ->
				personSeenBy(use.user())
					.map(person -> PowerAim.choose(person, WHERE))
					.orElseGet(() -> PowerAim.refused(NOBODY)));
}
```

The choice is held for `choice_ticks`. When a power has several effects that choose, each new choice starts that time again for all of them. The cost is taken and the cooldown starts on the second use only. If it does not come in time, nothing happens. Check that the choice still makes sense, since the person can die or leave in between. Only the effect that made a choice gets it: the pool's checks and costs, its cooldown cuts and `SkillEvents.POWER_USED` see the use without one.

### An Effect At The End Of The Clip

A power's effect comes at once and its clip plays alongside. With `cast_ticks`, the clip and the sound start on the press, the clip is timed to that many ticks, and the effect comes when it ends. The power is checked on the press and again at the end. The cost is taken and the cooldown starts at the end. Damage stops it, and so do dying and leaving, and then nothing is used up. When damage stops a power that needs two uses, its first choice is still held until its own time runs out.

### The Power Bar

Each pool has a bar of five slots, saved with its progress. A power the player learns goes to the first empty slot from the second on, then to the first slot, and stays off the bar when it is full. A pool can use another order: `barOrder(0, 1, 2, 3, 4)` fills from the first slot. A power that is forgotten leaves the bar. A power whose file is missing is not shown, and its slot is kept until the file is back.

| Method in `PlayerPowers` | What it does |
| --- | --- |
| `bar(player, pool)` | The `PowerBar` with the powers that work now. Works on both sides |
| `place(player, pool, slot, skill)` | Puts a power on a slot. If it was on another slot, the two swap |
| `clearSlot(player, pool, slot)` | Empties a slot |
| `pages(player)` | The pools whose bars the player can use, in the order of their pages. Works on both sides |

Slots count from 0. `place` and `clearSlot` run on the server and return a refusal if there is one. A client asks for the same with `SkillRequests.placePower(pool, slot, skill)` and `SkillRequests.clearSlot(pool, slot)`, and the server checks it.

In a `PowerBar`, `slots()`, `get(slot)` and `slotOf(skill)` read it. `with`, `placed`, `filled`, `cleared`, `without` and `keeping` return a changed copy, for a mod that sets a bar itself with `withBar` on the progress.

### Pages And Keys

Every pool with at least one power in a tree that is open to the player has a page of its own. The same keys work every page, and the page key turns to the next one. With one page the page key does nothing and no page sign is drawn. The page a player last turned to or used a power from is kept until they leave.

The module registers these keys once, however many mods use it, and the player can change them:

| Key | Default |
| --- | --- |
| `SkillKeys.power(slot)`, for slots 0 to 4 | R, G, V, B and N |
| `SkillKeys.page()` | Full stop |
| `SkillKeys.screen()` | K, for [the skill screen](#the-skill-screen) |

They are registered through [`controls`](controls.md) with `inWorld()`, so a key with a narrower condition gets the press first. The `guns` reload key, for example, takes R while the player holds a gun. A mod can add a situation in which a power key should win after all, with [`Controls.alsoWhen`](controls.md#a-second-situation):

```java
Controls.alsoWhen(SkillKeys.power(0), Conditions.inWorld(), GunConditions.nothingToReload());
```

The screen key works on the skill screen too, where it closes it, unless it is set to the left mouse button. Holding it down opens or closes the screen once.

`SkillKeys` is for client code. `SkillKeyNames` holds the id of each key and works on the server too, for a message that names the player's own key. It has `power(slot)`, `PAGE` and `SCREEN`. Slots count from 0 here as well, while the ids count from 1, so `power(0)` is `key.gb_skills.power_1`:

```java
Text.translatable("my_mod.new_point", Text.keybind(SkillKeyNames.SCREEN));
```

### Drawing The Bar

The module draws the page the player is on: each slot with its icon, its key, and a shade with the seconds left while the power cools down. It draws up to the last slot with a power on it, and nothing when the page has none. It hides with the HUD and for spectators.

A mod gives its pool a look of its own from its client entrypoint. What it leaves out stays as the plain default, which is a column in the middle of the right edge.

```java
PowerBarLook.register(
	MySkills.POOL,
	PowerBarLook.builder()
		.slots(Identifier.of("my_mod", "bar/slot"), Identifier.of("my_mod", "bar/empty_slot"))
		.place(PowerBarPlace.besideHotbar())
		.marks((player, skill) -> PowerMark.NONE.withText("1", 0x80FF20))
		.build());
```

| Builder method | What it sets |
| --- | --- |
| `slots(filled, empty)` | The GUI sprites of a slot, 22 by 22 |
| `cooldown(sprite)` | The GUI sprite of the shade over a power that cools down, 16 by 16 |
| `pageSign(sprite)` | The GUI sprite behind the page number, 22 by 9 |
| `place(place)` | Where the bar stands: `PowerBarPlace.rightEdge()`, `besideHotbar()`, or a function from a `PowerBarSpace`, which has the size of the screen, to a `PowerBarSpot` |
| `marks(marks)` | A `PowerMark` for each power: a tint for the icon, a tint for the slot behind it and a short text on it, such as its price and whether the player can pay it |
| `keyColour(rgb)`, `secondsColour(rgb)` | The colours of the texts |

#### Clear Of Other Huds

`raisedBy(taken)` keeps a place clear of something else that is drawn at the bottom of the screen. `taken` is asked on every frame how many pixels that takes. At 0 the place stays where it is. Otherwise the place is worked out as if the screen ended 3 pixels above what is taken, so `besideHotbar()` stands just above it and `rightEdge()` is the middle of the height that is left. A mod with guns uses it for the [ammo counter](guns.md#the-ammo-counter):

```java
PowerBarPlace.besideHotbar().raisedBy(GunHud::counterHeightOnRight)
```

A place function of the mod's own can do the same for a space it is given: `withoutBottom(taken)` on `PowerBarSpace` returns that space with `taken` pixels less at the bottom.

The game's subtitles keep clear of the bar by themselves, however many there are and however long. They sit above a row, and to the left of a column that reaches down to where five of them would be.

### Clips And Sounds

The clip plays through the [`animation`](animation.md) module: on the arms for the user in first person, and on the whole body for everyone else. It uses `ClipChannel.ACTION`. The module depends on GeckoLib for this, so a mod that uses `skills` [adds GeckoLib](releasing.md#using-a-module-in-a-mod).

### Cues

A cue is something only the user sees or hears, such as a tint over the screen. The mod registers it by id from its client entrypoint, and the power names it in `cue`:

```java
PowerCues.register(
	Identifier.of("my_mod", "shadow"),
	new PowerCue() {
		@Override
		public void start(Identifier skill, int ticks) {
			tintFor(ticks);
		}

		@Override
		public void end(Identifier skill) {
			clearTint();
		}
	});
```

`start` is called when the power takes effect, with how long it lasts, and again if that time changes. `end` is called once when it ends, and when the player disconnects. For a power that does not last, `ticks` is 0 and `end` follows at once.

## The Skill Screen

The skill key opens one screen with a tab for each pool the mods gave one. A tab shows the pool's trees, the player's points and the pool's power bar. It opens on the tab the player last used, which is kept until they leave.

![The skill screen in the default look, with the box of a power open](https://github.com/grabartley/minecraft-shared/blob/images/pr-103/docs-default.png?raw=true)

A mod registers a tab from its client entrypoint, with the name and the icon that stand on it:

```java
SkillTab.builder(
		MySkills.POOL,
		Text.translatable("my_mod.skills.name"),
		Identifier.of("my_mod", "textures/gui/skill/scout.png"))
	.title(Text.translatable("my_mod.skills.title"))
	.theme(MyTheme.THEME)
	.refuseWhen(
		player ->
			MySettings.skillsOn()
				? Optional.empty()
				: Optional.of(Text.translatable("my_mod.skills.off")))
	.register();
```

| Builder method | What it sets |
| --- | --- |
| `title(text)` | The title at the top. Without it, the name of the tab |
| `theme(theme)` | [The look](#a-theme). Without it, `SkillTheme.DEFAULT` |
| `refuseWhen(reason)` | A function that returns a message when the player may not use the tab, or empty when they may |
| `branchLook(look)` | A function from the player and a branch to a `SkillBranchLook`: `PLAIN`, `CHOSEN`, whose name is underlined, or `CLOSED`, whose name is struck through |
| `rankText(text)` | The lines that say what a rank does, for a mod that wants [its own](#the-box-of-a-skill) |
| `notes(notes)` | More [lines about a skill](#the-box-of-a-skill), such as a cost or a need of the mod's own |
| `footer(mostLines, lines)` | Lines of text under the power bar. The screen keeps room for `mostLines` |

### Tabs

Tabs stand in the order of their pool ids. With one tab, no tab row is drawn. A pool has no tab when its `refuseWhen` refuses, when it is switched off, or when no tree that is open to the player has a skill. When that leaves no tab at all, no screen opens and the reason of the first pool, in the same order, shows on the action bar. A tab that closes while the screen is open goes away, and the screen closes with the last one.

`SkillScreens.open()` does what the key does, for a button or an item of the mod's own. `SkillScreens.open(pool)` opens the tab of that pool, or shows why it can't. Both return whether a screen opened.

### The Tree

Each branch is a band, in the order of its `order` field, with its emblem and name. A skill stands at its `column`, from left to right, and its `row`, from top to bottom. A line joins it to each skill it needs in its branch, and lights up once the player has that skill. No line is drawn to a skill it needs in another branch, but the skill's box names it.

The frame of a skill says whether its next rank can be learned now, whether it is learned, or whether it can't be learned yet. The three frames differ in shape, and a locked skill's icon is dimmed. Pips under the frame show the rank of a skill with more than one.

### The Box Of A Skill

Pointing at a skill shows its name, description, rank, what it does now, what its next rank does, how long a power lasts and cools down, its cost, what it needs, and why it can't be learned yet. The cooldown is the one in the file, before any cuts.

The numbers come from the skill's file. Attribute modifiers read as they do on items. A named number in `values` needs a translation, and one without a translation is left out:

| Translation key | What it is |
| --- | --- |
| `skill.<namespace>.<path>` | The name of a skill |
| `skill.<namespace>.<path>.description` | Optional. A line about it |
| `skill_branch.<namespace>.<path>` | The name of a branch |
| `skill_value.<namespace>.<path>` | A line for a named number. `%1$s` is the number, and `%2$s` is the number as a percentage, so 0.25 is 25. Write `%%` for a percent sign |

For the value `my_mod:quiet_steps` above, `"skill_value.my_mod.quiet_steps": "Steps are %2$s%% quieter"` reads "Steps are 25% quieter" at rank 1. A slash in a path becomes a dot in its key. `SkillNames` builds these names and keys, for a mod that shows a skill somewhere else.

A mod that needs other lines gives `rankText` a function from the player, the skill's id, the skill and a rank to a list of texts. It can add to `SkillRankText.FROM_DATA`, which is the default. Read the numbers from the skill there too, so the box never says something else than the skill does.

`notes` adds lines that don't depend on the rank, below the cost and the needs. It is a function from the player, the skill's id and the skill to a list of texts, for something like a price in health or a stage the player must reach.

`SkillTooltip.draw` draws a box in the look of a theme on any other screen of the mod, and keeps it inside the window.

### Mouse And Keyboard

Everything works with either:

| To | With the mouse | With the keyboard |
| --- | --- | --- |
| Go to a skill, slot or tab | Point at it | Tab and the arrow keys |
| Learn the next rank | Click the skill | Space, or Enter on a skill that is not a power the player owns |
| Put a power on the bar | Drag it onto a slot | Enter on the power, then Enter on a slot |
| Move a power, or swap two | Drag one slot onto another | Enter on a slot, then Enter on another |
| Clear a slot | Drag the power off the bar | Delete or Backspace on the slot |
| Scroll | The wheel or the scroller | Page Up, Page Down, Home and End, and the up and down arrows until something is selected |
| Change tab | Click the tab | Ctrl+Tab and Ctrl+Shift+Tab, or Enter on the tab |
| Close | | Escape or the skill key. Escape first puts down a power that is being moved |

Moving the mouse clears what the keyboard had selected, and puts back a power it was moving. Holding a key down does its action once. If the selected skill was scrolled out of view, the first press only brings it back.

The screen changes when the server answers, not on the click. The narrator reads the name, rank and state of a skill, and the slot, key and power of a slot.

The points at the top and the power bar at the bottom stay in place while the trees scroll. When the window is too small for that, the whole screen is drawn smaller.

### A Theme

A `SkillTheme` holds the look of a tab. What a mod leaves out stays as in `SkillTheme.DEFAULT`.

```java
public static final SkillTheme THEME =
	SkillTheme.builder()
		.backdrop(SkillBackdrop.tiled(Identifier.ofVanilla("textures/block/stone.png"), 16, 16))
		.panel(Identifier.of("my_mod", "skills/panel"))
		.lines(
			SkillLineStyle.of(
				SkillStroke.solid(1, 0xFF808080).dashed(3, 3), SkillStroke.solid(1, 0xFFFFFFFF)))
		.textColours(0xFFE9A8, 0xFFFFFF, 0xA0A0A0)
		.build();
```

| Builder method | What it sets |
| --- | --- |
| `backdrop(backdrop)` | What is drawn behind the panel: `SkillBackdrop.tiled(texture, width, height)`, or a function that draws it. Without it, the game's own blur |
| `panel(sprite)` | The panel |
| `header(sprite)` | Behind the name of a branch, 13 high |
| `tooltip(sprite)` | The box of a skill. Without it, the game's own tooltip |
| `point(icon)` | The icon beside the free points, 16 by 16 |
| `experience(bar, fill)` | The experience bar, 13 high, and what fills it |
| `scroller(track, normal, hovered)` | The scroller, 6 wide |
| `tabs(normal, hovered, selected)` | A tab, 20 high |
| `frames(size, learned, available, locked)` | The frame of a skill in each state, 16 to 32 pixels square. Give each state a shape of its own, not only a colour |
| `pips(filled, empty)` | A rank the player has and one they don't, 4 by 4 |
| `slots(filled, empty, lifted, target)` | A slot of the power bar, 22 by 22: with a power, without one, while its power is being moved, and under a power that is being moved |
| `lines(style)` | The lines between skills |
| `textColours(title, text, muted)` | The colours of the texts |
| `stateColours(learned, available, refused)` | The colours of the line in a skill's box that says its state |
| `rules(line, edge)` | The two colours of the rules above and below the trees |
| `shade(colour)` | The shade where the trees go on past the edge |
| `focus(colour)` | The outline of what the keyboard has selected |
| `sounds(learn, place)` | The sounds when the player asks to learn a skill and when they change the bar |

The images are GUI sprites, and one that is drawn at more than one size needs nine-slice scaling in its `.mcmeta` file. The point icon follows [the rule for icons](#data-files). Text colours are `0xRRGGBB`. The colours in `rules`, `shade`, `focus` and lines start with their opacity, `0xAARRGGBB`.

`SkillLineStyle.of(unlit, lit)` takes a `SkillStroke` for each state. `SkillStroke.solid(width, colour)` is a plain line, `SkillStroke.textured(width, across, down)` draws one with a sprite for each direction, and `dashed(length, gap)` breaks either up. `withEdge(stroke)` on the style draws a wider line behind, and `reaching(pixels)` makes lines go that far under the frames, for frames that don't fill their square.

![The same screen with a theme of its own](https://github.com/grabartley/minecraft-shared/blob/images/pr-103/docs-themed.png?raw=true)

## Switching Off

While the condition in `enabledWhen` is false, or a tree's condition is, the skills it covers give no values and no modifiers and cannot be learned. A pool that is switched off also pays no experience. Nothing learned is lost, and it all works again as soon as the condition is true. Conditions are asked often, so keep them quick.

### Rules That Run On Both Sides

The client asks `enabledWhen`, `freeWhen`, tree conditions and learning checks as well as the server, to know what works and what can be learned. A rule must give the same answer on both sides, so read only what the client knows about its own player: something the game sends, such as the experience level, or an attachment the mod syncs with `syncWith`. Command tags and scoreboard data on the server are not sent. The server always has the last word.

## Events

`SkillEvents` tells the mod what happened, so it can show its own message and play its own sound. They cover every pool, those of other mods too, so check which one it is about.

| Event | What it gives |
| --- | --- |
| `EXPERIENCE_GAINED` | The player, the pool and the amount that was paid. A capped pool can keep less of it when the player fills up. `gainExperience` returns the amount that was kept |
| `POINTS_EARNED` | The player, the pool and how many points |
| `SKILL_LEARNED` | The player and the `LearnAttempt`, whose branch names the tree. Its `progress()` is from before the skill was learned, and `PlayerSkills.progress` returns the new one |
| `SKILLS_FORGOTTEN` | The player, the pool and each forgotten rank with what it cost, newest first |
| `POWER_USED` | The player and the `PowerUse`, after the power took effect |

## Moving A Mod's Old Save Onto The Module

A mod that already saved skills in a player attachment names that attachment, the codec it was saved with, and a function that turns the old data into progress for its pools:

```java
SkillMigration.adopt(
	Identifier.of("my_mod", "skills"),
	OldSkills.CODEC,
	old ->
		Map.of(
			POOL,
			PoolProgress.EMPTY
				.withEarned(old.points())
				.withExperience(old.experience())
				.withLearned(old.skills())
				.withRevision(old.revision())));
```

`withLearned` takes a `LearnedSkill(skill, paid)` for each rank, oldest first, so a skill at rank 2 is in the list twice. Call `adopt` when the mod starts, and stop registering the old attachment in the mod. Set the old revision too, or a pool with a revision above 0 gives every point back.

The old data is read once, when the player joins, and then removed. If it cannot be read, the module logs why and keeps the old data as it was, and tries again the next time they join. If the player already has progress in a pool, the two are added together, and a skill known in both keeps its higher rank and is paid for once.

The module knows nothing about attribute modifiers the mod put on itself. They are saved with the player, so remove them by their old ids when the player joins, or the player has the old bonus and the new one.

The module keeps skills for players only. If the mod also saved skills on mobs under the same id, `adopt` returns an `OldSkills` that reads them. Keep the mobs' skills in a new attachment of the mod's own, and move them when a mob loads:

```java
private static final OldSkills<SavedSkills> OLD_SKILLS = SkillMigration.adopt(...);

ServerEntityEvents.ENTITY_LOAD.register(
	(entity, world) -> {
		if (entity instanceof MobEntity) {
			OLD_SKILLS.take(entity).ifPresent(old -> entity.setAttached(MOB_SKILLS, old));
		}
	});
```

`take` returns the old data and removes it from the entity. If it cannot be read, `take` logs why, returns empty and leaves it as it was.

Saved cooldowns move the same way, from the old attachment to the game time at which each power is ready:

```java
SkillMigration.adoptCooldowns(
	Identifier.of("my_mod", "cooldowns"),
	Codec.unboundedMap(Identifier.CODEC, Codec.LONG),
	readyAt -> readyAt);
```

The test server's two sample mods are worked examples, in `CrewSkills` and `CovenSkills`, with their tabs and a theme in `SkillTabFixtures` and their files under `test-server/src/main/resources/data/`. The first has four trees that share a pool. The second has two trees with a pool each, a check of its own and an old save. `CrewPowers` has a plain power, a lasting one, one that needs two uses, one that acts at the end of its clip and one that does both. `CovenPowers` has the second mod's.
