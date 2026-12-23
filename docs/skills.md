# Skills

The `skills` module (mod id `gb_skills`) runs skill trees on the server. It reads trees, branches and skills from data files, gives players experience and points, decides who may learn what, applies what a learned skill does, and saves it all. What a mod's skills are, how players earn experience and any rules of its own stay in the mod.

Mods import only from `com.grahambartley.shared.skills.api` and, in client code, `com.grahambartley.shared.skills.client.api`. Every other package is internal and can change in any release.

## Adding It To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. [Register a pool](#pools) for each set of points a player has.
3. [Write the data files](#data-files) for the trees, branches and skills.
4. [Pay experience](#experience-and-points), [let players learn](#learning) and [read what they own](#what-a-player-owns).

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
| `emblem` | Optional. A texture for the branch |
| `learnable` | Optional, true by default. When false, players cannot learn its skills, but ones they already own keep working |
| `extra` | Optional. The mod's own data |

A skill, in `data/<namespace>/gb_skills/skill/`:

| Field | What it is |
| --- | --- |
| `branch` | The branch it belongs to |
| `icon` | Its texture |
| `column`, `row` | Its place in the branch, each from 0 to 31. A skill's column is one more than the deepest skill it needs in its own branch, or 0 if it needs none there |
| `requires` | Optional. The skills it needs, from any branch of the same tree |
| `ranks` | 1 to 3 ranks |
| `extra` | Optional. The mod's own data |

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

`SkillData.of(world)` returns everything that is loaded: `trees()`, `branches()` and `skills()` in the order to show them, `tree(id)`, `branch(id)` and `skill(id)` for one, and `branchOf(skill)` and `treeOf(skill)`. `SkillData.of(trees, branches, skills)` builds the same from three maps, for a unit test. `tree.isOpenTo(player)` says whether the player meets the tree's condition, and `SkillConditions.test(id, player)` asks any condition. A condition nobody registered is never met, and `SkillConditions.isRegistered(id)` says if it was.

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
| `givePoints(player, pool, points)` | Gives points without making the next earned point cost more |
| `takePoints(player, pool, points)` | Takes points away, free ones first. If there are not enough, the newest skills are forgotten until there are. A player who is halfway to the next point stays halfway. Returns the ranks that were forgotten |
| `forgetAll(player, pool)` | Forgets every skill and gives back the points paid for them |
| `clear(player, pool)` | Removes everything the player has in the pool, points, experience, skills, bar and notes. Returns the ranks that were forgotten |
| `update(player, pool, progress -> ...)` | Changes saved progress directly, for anything the others do not cover. It sends no events and always keeps the saved revision |

`SkillCommands.add(command, pool)` adds two commands for permission level 2 under a command of the mod's own: `points <player> <amount>` gives points, and `reset <player>` makes a player forget every skill and gives the points back.

## Learning

The client asks with `SkillRequests.learn(skill, rank)` and the server decides. It refuses, for the first of these reasons that fits, and shows the reason above the player's hotbar:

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

Progress also has a place for a `PowerBar` of five skills, which is empty until a mod sets it with `withBar`. `slots()` and `get(slot)` read it, counting from 0, and `with(slot, skill)`, `cleared(slot)` and `without(skill)` return a changed copy. A skill that is forgotten leaves the bar.

Each `with` method on progress returns a changed copy too. Earned and given points are each kept from 0 to `PoolProgress.MAX_POINTS`, which is 100,000.

## Switching Off

While the condition in `enabledWhen` is false, or a tree's condition is, the skills it covers give no values and no modifiers and cannot be learned. A pool that is switched off also pays no experience. Nothing learned is lost, and it all works again as soon as the condition is true. Conditions are asked often, so keep them quick.

### Rules That Run On Both Sides

The client asks `enabledWhen`, tree conditions and learning checks as well as the server, to know what works and what can be learned. A rule must give the same answer on both sides, so read only what the client knows about its own player: something the game sends, such as the experience level, or an attachment the mod syncs with `syncWith`. Command tags and scoreboard data on the server are not sent. The server always has the last word.

## Events

`SkillEvents` tells the mod what happened, so it can show its own message and play its own sound. They cover every pool, those of other mods too, so check which one it is about.

| Event | What it gives |
| --- | --- |
| `EXPERIENCE_GAINED` | The player, the pool and the amount that was paid. A capped pool can keep less of it when the player fills up |
| `POINTS_EARNED` | The player, the pool and how many points |
| `SKILL_LEARNED` | The player and the `LearnAttempt`, whose branch names the tree. Its `progress()` is from before the skill was learned, and `PlayerSkills.progress` returns the new one |
| `SKILLS_FORGOTTEN` | The player, the pool and each forgotten rank with what it cost, newest first |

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

The test server's two sample mods are worked examples, in `CrewSkills` and `CovenSkills`, with their files under `test-server/src/main/resources/data/`. The first has three trees that share a pool. The second has two trees with a pool each, a check of its own and an old save.
