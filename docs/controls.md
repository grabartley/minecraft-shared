# Controls

The `controls` module (mod id `gb_controls`) lets key bindings from different mods share a key. Each binding says when it applies. When a key is pressed, the binding with the most specific conditions gets the press, and no other binding does. No mod names another mod's binding or checks whether another mod is installed.

Minecraft 1.21.1 keeps one binding per key, so without this module only one of two bindings on the same key ever fires in the world, and the controls screen marks both in red. Our mods already share keys: R for Nightborn's first power, Total Storage's deposit all and the `guns` reload key, V for Nightborn's third power, Total Storage's quick stack and Hardwired's talk key, and B for Nightborn's fourth power and Total Storage's sort.

## Adding It To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Register every key binding through `Controls.register` in the mod's client entrypoint, in place of `KeyBindingHelper.registerKeyBinding`, with the conditions under which it applies.

```java
KeyBinding firstPower = Controls.register(
	new KeyBinding("key.nightborn.power_1", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.category.nightborn"),
	Conditions.inWorld());

KeyBinding depositAll = Controls.register(
	new KeyBinding("key.totalstorage.deposit_all", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.totalstorage"),
	Conditions.screen(TerminalScreen.class));
```

Read the binding as before: `wasPressed()` and `isPressed()` in the world, and `matchesKey(keyCode, scanCode)` or `matchesMouse(button)` in a screen. Each answers only for the binding that gets the key in the current situation. On a key where no binding has conditions, they answer as in vanilla.

Mods use only `Controls`, `Conditions`, `Condition` and `Situation`. `Controls.situation()` gives the current situation, for a mod that wants to check a condition itself. The classes in the `impl` packages are internal and can change in any release.

The `guns` module registers its reload key, R by default, through this module with `inWorld()` and `holdingItem(GunItem.class)`, as [Guns](guns.md#reloading) describes. Its interact key, O by default, takes O only while a gun is in the main hand, or a gun with a [light](guns.md#effects) is in the off hand. The `skills` module registers five power keys, a page key and a screen key with `inWorld()`, and the screen key also with the skill screen open, as [Skills](skills.md#pages-and-keys) describes.

## Conditions

`Conditions` makes each condition:

| Condition | Holds when |
| --- | --- |
| `inWorld()` | The player is in a world and Minecraft sends keys to it: no screen is open, or only the pause screen with its menu hidden |
| `screen(type)` | A screen of that class, or of a class that extends it, is open |
| `holdingTag(tag)` | The player holds an item in that tag in either hand, in the world or in a screen |
| `holdingItem(type)` | The player holds an item of that class, or of a class that extends it, in either hand |
| `holdingInMainHand(type)` | The player holds an item of that class, or of a class that extends it, in the main hand. It implies `holdingItem` of the same class, so it is the more specific of the two |
| `anyOf(conditions...)` | At least one of the given conditions holds. A binding with one of those conditions, or a narrower one, is more specific |

A binding that applies in several screens that share no class names each one with `anyOf`, as Hardwired's talk key does with `anyOf(screen(BroadcastDeskScreen.class), screen(DialScreen.class))`. It leaves its key free in every other screen and in the world.

A binding holds when all of its conditions hold. A binding with no conditions, such as every vanilla binding and any binding a mod registered without this module, holds whenever vanilla would let it. So a binding with `inWorld()` is more specific than a vanilla binding on the same key, and takes that key in the world.

A mod can add its own condition by implementing `Condition`. Two conditions are the same condition when they are `equals`, so make it a record or a single instance. Override `implies` when one condition always holds while another does, as a screen or item class implies the class it extends, and `excludes` when two conditions can never hold together, as `inWorld()` excludes every screen.

### A Second Situation

`Controls.alsoWhen(binding, conditions...)` adds another set of conditions to a binding that is already registered. The binding then applies when either set holds, and each set is compared with other bindings on its own. A mod uses it for a key it did not register, such as a power key of the [`skills`](skills.md#pages-and-keys) module that should win over reload while there is nothing to reload:

```java
Controls.alsoWhen(SkillKeys.power(0), Conditions.inWorld(), GunConditions.nothingToReload());
```

[`GunConditions.nothingToReload()`](guns.md#reloading) implies `holdingItem(GunItem.class)`, which makes it the more specific of the two. A condition of a mod's own does the same by overriding `implies`.

## Which Binding Gets The Press

On a key press, every binding on that key whose conditions hold is a candidate. Binding A is more specific than binding B when A's conditions include all of B's and at least one more. The candidate that no other candidate is more specific than gets the press.

| Keys on R | Situation | Gets the press |
| --- | --- | --- |
| First power `inWorld()`, reload `inWorld()` and `holdingItem(GunItem.class)` | In the world holding a gun | Reload |
| The same | In the world with no gun | First power |
| First power `inWorld()`, deposit all `screen(TerminalScreen)` | In a storage terminal | Deposit all |
| Deposit all `screen(TerminalScreen)`, a vanilla binding with no conditions | In any other screen | The vanilla binding |

When no binding on the key holds, nothing gets the press.

Holding a key follows the same choice. The binding that got the press stays pressed until the key is let go, even if the situation changes while the key is down, so a held binding such as push to talk never sticks and never hands over to another binding mid press. On Windows and Linux, Minecraft also reads which keys are down when a screen closes. Only the chosen binding on each key is pressed then, and a toggle binding such as toggle sneak that lost the key keeps its state.

Inside the module, `KeyChoice` holds these rules with no Minecraft client code, and `KeyDispatch` applies them to Minecraft's own key handling.

## Conflicts

Only a real tie is a conflict: two bindings on one key that can both hold at once with neither more specific, such as two bindings with the same conditions, or `holdingTag(swords)` and `holdingTag(guns)` in the world. When a tie happens, the press goes to the binding Minecraft would have chosen. If Minecraft chose a binding that does not apply, the tied binding whose id sorts first gets it. Only that binding answers `matchesKey` and `matchesMouse`, so a screen and the world agree on which binding has the key.

A binding with `inWorld()` beats a vanilla binding on the same key without a conflict, because it is more specific. So if a player moves a mod key with `inWorld()` onto W, walking forward stops in the world and the controls screen shows nothing in red.

The controls screen marks only real ties in red. A pair that resolves by specificity, such as reload and the first power, and a pair that can never hold together, such as a world binding and a screen binding, are not marked.
