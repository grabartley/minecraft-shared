# Animation

The `animation` module (mod id `gb_animation`) plays clips on players. A clip moves the arms and held item in first person and the whole body in third person. It blends in and out, and every player nearby sees it. Clips are files in a mod's assets, so a resource pack can replace them.

The module poses the player model the game already draws, so armour, capes, skins, held items and the wounds from [`gore`](gore.md) all move with it.

Mods import only from `com.grahambartley.shared.animation.api` and, in client code, `com.grahambartley.shared.animation.client.api`. Every other package is internal and can change in any release.

## Adding It To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. The module reads clips with GeckoLib, at the version in [Fabric, Loom And GeckoLib](design.md#fabric-loom-and-geckolib) or newer, and does not nest it. The mod depends on GeckoLib itself.
3. Add the mod's [clip files](#clip-files).
4. Start and stop clips [from the server](#playing-a-clip).

A mod with guns does not start gun clips itself. The `guns` module does: its own built-in clips, or the [`clips`](guns.md#clips) a gun's data file names.

## Playing A Clip

```java
Clip wave = new Clip(Identifier.of("my_mod", "gestures"), "wave");

PlayerClips.start(player, ClipPlay.once(wave, ClipChannel.ACTION));
```

`PlayerClips` runs on the server:

| Method | What it does |
| --- | --- |
| `start(player, play)` | Plays a clip for the player and everyone who can see them. Starting a held clip that is already playing changes nothing |
| `startForOthers(player, play)` | Plays it for everyone but the player, for a clip the player's own game starts at once by itself |
| `stop(player, channel)` | Blends out whatever the server started on the channel. A clip the player's own game started there plays on |
| `playing(player, channel)` | What is playing on the channel. A clip played once with no length counts as playing until it is replaced or stopped, since the server does not read clip files |

A player who arrives while a clip plays sees it from where it has got to. Clips keep playing when a player changes world or returns from the End, and end when they die.

`ClipPlay` says how a clip plays:

| Method | What it does |
| --- | --- |
| `once(clip, channel)` | Plays to the end and blends out |
| `held(clip, channel)` | Plays until it is stopped. A looping clip loops and any other stays on its last frame |
| `blending(in, out)` | Ticks to blend in and out, from 2 to 4 each. 3 by default |
| `lasting(ticks)` | Stretches or squeezes the clip to last this long. 0, the default, keeps its own length |
| `afterBlend()` | Holds the first frame until the clip has blended in, for a clip whose start must be seen |
| `followingLook()` | Turns the arms and body to where the player looks, for aiming. When the player lies down to crawl or swim, the arms reach ahead to where they look and the body stays flat |
| `keepingHeadStill()` | Uses only the clip's own head pose, so the head does not turn with the look |
| `keepingHandsStill()` | Leaves the held item where it is in first person when the clip has no [first person version](#in-first-person) |
| `with(hand)` | The hand the clip is for, as below. By default it plays as it was made |

A clip plays on a `ClipChannel`, which has an id and a priority. Starting a clip replaces the one on the same channel. Clips on different channels play together, and where two move the same bone the higher priority wins. `ClipChannel.POSE` (0) is for how a player stands and `ClipChannel.ACTION` (100) for what they do. A mod can make its own.

Make every clip for a right handed player. `ClipHand` mirrors it when the item is on the left, for a left handed player or the off hand:

| Hand | What it does |
| --- | --- |
| `AS_AUTHORED` | Never mirrors |
| `MAIN`, `OFF` | Plays for the item in that hand, with both arms |
| `ONLY_MAIN`, `ONLY_OFF` | Moves only the arm that holds the item, so each hand can play its own clip |

### On The Client

`ClientClips` starts and stops clips on one client without waiting for the server. Use it with `startForOthers`, so the player sees their own clip with no delay. Clips started here end when the player changes world, so start a held one again there. It also tells a renderer what is playing:

| Method | What it does |
| --- | --- |
| `start(player, play)`, `stop(player, channel)` | Plays or stops a clip on this client only. This stops any clip, even one the server started |
| `playing(player, tickDelta)` | Each clip playing on the player and how many seconds into it they are, for a model with parts of its own to move, such as a magazine |
| `pose(player, tickDelta)` | The blended pose, by bone. `bodyBone` is third person and `viewBone` is first person |
| `seconds(clip)` | How long a loaded clip is |
| `variable(name, value)` | Gives clips a Molang variable, such as `variable.my_mod_spread`, worked out for each player as they are drawn. Set it up once, when the client starts |
| `check(clips)` | Logs each clip that no loaded file has, once. Call it when a player joins a world, so a wrong name shows in the log at once |

A clip that is missing moves nothing, leaves the clips under it playing, and is logged once each time resources load.

## Clip Files

A clip is written `<namespace>:<file>#<clip>`, such as `my_mod:gestures#wave`. That is the clip `wave` in `assets/my_mod/animations/gestures.animation.json`, a Bedrock animation file as Blockbench exports it. Files reload with the game's resources.

Make clips in Blockbench on a rig the size of the vanilla player, with these bones. The model faces north. These are Blockbench's own coordinates, where the player's right is positive x:

| Bone | Parent | Pivot |
| --- | --- | --- |
| `root` | none | 0, 0, 0 |
| `body` | `root` | 0, 12, 0 |
| `head` | `body` | 0, 24, 0 |
| `right_arm`, `left_arm` | `body` | 5, 22, 0 and -5, 22, 0 |
| `right_leg`, `left_leg` | `root` | 2, 12, 0 and -2, 12, 0 |
| `item_right`, `item_left` | the arm on that side | 6, 12, 0 and -6, 12, 0 |

`item_right` and `item_left` move the held item in the [first person version](#in-first-person) only. In third person the item stays in the hand and follows the arm.

The module moves no other bone, but it still reads them. A mod that draws a player rig of its own, such as one with knees, gets every bone of a clip from `ClientClips.pose`.

A bone the clip does not turn keeps what the game does with it, so the legs still walk under a clip that moves only the arms. An arm turned 90 degrees on x points forward.

### In First Person

A clip with no first person version still shows: the held item sways with the arm that holds it. For more, add a second clip to the same file, named the same with `.first_person` at the end. It plays in place of that sway, at the same time as the main clip, and moves these bones:

| Bone | What it moves |
| --- | --- |
| `right_hand`, `left_hand` | The arm and its item together, about the shoulder |
| `item_right`, `item_left` | The held item, about the grip |
| `right_arm`, `left_arm` | The bare arm, which slides into view, such as a hand that brings a magazine |

Positions are in sixteenths of a block from where the game holds the item. An item moves to the middle of the screen at about -8.5 on x.

The built-in gun clips are a worked example, with every gun clip in both views: `one_handed.animation.json` and `two_handed.animation.json` in `guns/src/client/resources/assets/gb_guns/animations/`.

## Testing Clips

In a [gametest](gametest.md), ask `PlayerClips.playing` what a player is playing. The channels of gun clips are in [`GunChannels`](guns.md#clips). The module's own tests cover sending it to everyone nearby.
