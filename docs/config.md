# Config

The `config` module (mod id `gb_config`) gives every mod the same settings system. A mod declares its settings once, in sections. From that one spec the module makes the JSON files, the operator commands, the sync to players and the config screen, and checks every edit with the same rules wherever it comes from.

Mods import only from `com.grahambartley.shared.config.api` and, in client code, `com.grahambartley.shared.config.client.api`. Every other package is internal and can change in any release.

The test server's `ConfigFixtures` is a worked example. One spec has a world section with most kinds of setting and a client section. A second, smaller one uses the `KEYS` command layout and a runtime choice. `ConfigGameTest` proves their commands, screen edits and sync on a running server. `/testsettings` opens the first spec's screen, which also shows the client settings of the second and those of `guns`, `awareness` and `gore`.

## Adding Config To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. Declare the mod's settings in a [spec](#declaring-settings) and register it in the mod's main entrypoint with `SPEC.register()`. Register it in `onInitialize`, so the spec is known before any world's save is opened and its file loads then.
3. Add the [lang keys](#lang-keys) for every section and setting, and a unit test that checks none are [missing](#testing-a-mods-settings).
4. Read values where the mod needs them, as [Reading Values](#reading-values) says.
5. Add the [Mod Menu entry](#mod-menu).
6. A mod that already had settings keeps its file, keys and commands with the [overrides](#keeping-an-old-mods-names).

## Declaring Settings

A setting is a handle declared as a constant. Sections group them, and the spec puts the sections together:

```java
public static final Setting<Boolean> ENABLED = Setting.bool("enabled", true);
public static final Setting<Integer> DELAY =
	Setting.integer("delay", 40, 1, 600).unit(SettingUnit.TICKS);
public static final Setting<Double> CHANCE =
	Setting.decimal("chance", 90.0, 0.0, 100.0, 0.5).unit(SettingUnit.PERCENT);
public static final Setting<Access> ACCESS = Setting.choice("access", Access.OWNER_ONLY);
public static final Setting<List<Identifier>> ITEMS =
	Setting.identifierList("items", RegistryKeys.ITEM, List.of(Identifier.ofVanilla("torch")));
public static final Setting<Map<Identifier, Boolean>> BLOCKS =
	Setting.identifierFlags("blocks", RegistryKeys.BLOCK, Map.of());
public static final Setting<Boolean> PARTICLES = Setting.bool("particles", true);

public static final ConfigSpec SPEC =
	ConfigSpec.builder("mymod")
		.section("general", ENABLED, DELAY, CHANCE, ACCESS, ITEMS, BLOCKS)
		.clientSection("visuals", PARTICLES)
		.build();
```

`Setting`, `ConfigSection` and `ConfigSpec` are made only through these calls. A mod never implements them itself.

`section` makes a world section: its settings belong to the world, sync to players and only operators change them. `clientSection` makes a client section: each player keeps their own copy on their machine.

A setting's id is `section.key`, for example `general.delay`. That one name is the JSON key, the command path, the lang key stem and the id sent over the network.

A section's name is one word that starts with a lower case letter, such as `general` or `gateLevers`. A setting's key is one word too, or several joined with dots for settings that belong together, such as `pickDuration.gold` and `pickDuration.iron`. Each part of a dotted key is a word of its own in the commands (`/mymod locks pickDuration gold 40`) and an object of its own in the file (`"pickDuration": {"gold": 40}`). A key cannot be the start of another in its section, so `mode` and `mode.gold` are refused together.

### Kinds

| Kind | Values | Control on the screen |
| --- | --- | --- |
| `bool` | `true` or `false` | An ON/OFF button |
| `integer` | Whole numbers from `min` to `max`. With `Integer.MAX_VALUE` as the `max` there is no upper limit, and the hint and the refusal read "1 or more blocks". Only a typed number too big to store names 2147483647. | A slider when the range has at most 100 steps, otherwise a digits-only text field |
| `decimal` | Numbers from `min` to `max` in multiples of `step` | The same as `integer`, counting steps |
| `choice` | The constants of an enum | A button that cycles through the options in player words |
| `runtimeChoice` | One name, up to 256 characters, that is only known while the game runs, such as a microphone. It is empty by default, which leaves the pick to the mod. See [Names Known While The Game Runs](#names-known-while-the-game-runs). | A button that cycles through the default, the names the mod gives and the held name |
| `identifierList` | Up to 4096 ids from one registry. Ids the registry does not have, such as those from a mod that is not loaded, are kept. | A button that shows how many are chosen and opens a [list](#lists-of-ids) with one ON/OFF row per id |
| `identifierAllowList` | An `identifierList` that says what is allowed, where an empty list allows every id. It reads "All" when it is empty. | The same button and list, with an Allow all row on top |
| `identifierFlags` | Up to 4096 ids from one registry, each `true` or `false`, for a mod that decides by itself and lets a server overrule it for one id. An id that is not in the map keeps the mod's own answer. Ids the registry does not have are kept. | The same button and list, with Default, ON and OFF on each row |

A default outside its range, off its step, or holding an id with nothing after its colon is refused when the setting is declared.

### Names Known While The Game Runs

A `runtimeChoice` holds a name the mod cannot list when it declares the setting. The mod's client code gives the names:

```java
public static final Setting<String> MICROPHONE = Setting.runtimeChoice("microphone");

RuntimeOptions.register(MyModConfig.MICROPHONE, Microphones::names);
```

- Register the names once, in the client entrypoint. They are read each time the screen is built or a client command is completed, so a device plugged in later shows up.
- The default reads as the lang key `<setting>.default`. Every other name reads as itself.
- A held name that is not one of the names is kept and stays on the button, so a device that is unplugged for a while is not forgotten.
- A command takes any name, spaces included, or `default` for the default. A client command suggests `default` and the names. A world setting's command suggests only `default`, because the server does not know a player's names.
- Chat turns several spaces in a row into one, so typed text that differs from a known name only in its spaces picks that name. Chat also limits the whole command to 256 characters, so a longer name can only be picked on the screen.

### Options On A Setting

| Option | What it does |
| --- | --- |
| `unit(SettingUnit)` | Adds a unit to the hint line and the shown value: ticks, seconds, minutes, days, blocks, chunks, hearts, items, times or percent. A percent setting holds 0 to 100, not 0 to 1. |
| `restartRequired()` | Says the change takes effect after a restart, in the tooltip and after a command sets it. |
| `rule(predicate, reasonKey)` | A check over more than one setting, for example a minimum below a maximum. An edit that breaks it is refused with the lang line `reasonKey`. |
| `rule(predicate, reasonKey, repair)` | The same check, with a function that turns values that break it into values that keep it, for example by lowering the minimum. It runs when a file loads (see [Files](#files)). Return `values.with(setting, value)`, and keep every other rule the changed settings are in. |
| `moved(oldSection, oldKey)` | Reads the old key, which can be dotted, when the new one is missing from the file. The next save drops the old key. |
| `hidden()` | Kept in the file and the commands, but not shown on the screen or in `status`. |
| `onChange(listener)` | Runs after an edit changes the value: on the server for a world setting, on the player's machine for a client setting. A listener that needs the server uses [`WorldSettings.onChange`](#reading-values). |
| `customRow()` | Marks the rare setting the standard controls cannot show. The mod's client code then registers a widget for it with `CustomRow.register(setting, draft -> widget)`. The widget reads the value being edited with `draft.value()` and changes it with `draft.set(value)`. For a player who cannot edit the setting, the screen sets the widget's `active` to false, and greys out its text if it is a `TextFieldWidget`. A widget that holds other widgets passes `active` on to them itself. |
| `jsonKey(key)`, `langKey(key)` | Keep an old mod's names. See [Keeping An Old Mod's Names](#keeping-an-old-mods-names). |

## Files

World settings live in `<world>/<modid>/server-config.json`. Client settings live in `config/<modid>/client.json`. By default the JSON is nested by section, then key:

```json
{
	"schemaVersion": 1,
	"general": {
		"enabled": true,
		"delay": 40
	}
}
```

- World settings load each time a world's save is opened, before the server starts, so code that runs while data packs, registries and biome changes load already sees them. Client settings load when the client starts.
- Saves are atomic: the module writes a temporary file and moves it over the real one.
- A missing file is written with the defaults.
- A file that does not parse, or whose root is not an object, is kept as `<name>.broken.<timestamp>.json`, and the defaults load with a warning.
- A key with the wrong JSON type loads that setting's default, with a warning that names it and the default. An `identifierAllowList` is the one exception, as the next point says. A boolean must be a JSON boolean. For a whole number setting, a number with an exponent too extreme to read, such as `1e2147483649`, counts as the wrong type. So does a `runtimeChoice` name over 256 characters.
- An `identifierList` or `identifierAllowList` is a JSON array of ids, and an `identifierFlags` is a JSON object of ids to `true` or `false`. An entry of the object that cannot be read is dropped with a warning that names it, and the rest is kept. An `identifierAllowList` does the same with its entries, so one bad entry never lifts the restriction. The words `all` and `none` are not ids, so they count as unreadable in the file. If nothing in it can be read, it holds only `gb_config:nothing`, an id that matches nothing, so it allows nothing until someone changes it, and a warning shows what the file held. An empty array allows everything. When the whole file does not parse, or the setting is missing from it, the default loads as for any other setting, so give the setting a default that is not empty if it must stay restricted then too. An `identifierList` with an entry that cannot be read loads its default. When the object gives one id both `true` and `false`, the first one counts and the warning names the other. An id with nothing after its colon is dropped from any of them, with a warning.
- A number out of range is clamped on load, and a decimal off its step is snapped to the nearest step, with a warning. A bad file never stops a world from loading.
- A file that breaks a rule with a repair is repaired on load, after every value is in its own range. A warning names each setting that changed, with both values. A repair counts only if its rule then holds, every value is in its range and on its step, and no other rule that held is broken. If not, or if the repair fails with an error, a warning says so and the values load as they are. A broken rule with no repair also loads as it is, and only edits are checked against it.
- A file with a newer `schemaVersion` than the mod knows loads the defaults and is never overwritten, so an older mod cannot destroy a newer mod's settings. Edits are refused until the mod is updated. A `schemaVersion` that cannot be read as a number counts as missing.
- A section's `jsonKey` can change where its settings sit. An empty key puts them at the top of the file, and a dotted key such as `explosive.gunpowder` nests them deeper. A setting's `jsonKey` can be dotted in the same way. Sections can share a key as long as no two settings land on the same path.
- Unknown keys are dropped on the next save, with a warning that names each one.
- A file the module had to fix on load is saved again straight away.

## Who Can Edit

One rule decides who can change world settings, for the screen and the commands alike.

- An operator at level 2 or above can edit on the screen and with commands.
- In singleplayer, the world's owner can edit on the screen even with cheats off, like vanilla's difficulty button. LAN guests never can.
- Commands that change settings always need operator level 2, in singleplayer too.
- The server checks every edit again. The screen's read-only look is only a courtesy.

## Commands

Each spec with world settings gets a command tree under its command root, which is the mod id unless the mod sets another:

| Command | Who | What it does |
| --- | --- | --- |
| `/<root>` or `/<root> help` | Anyone | Lists the commands the caller can run |
| `/<root> status` | Anyone | Lists every visible world setting and its value |
| `/<root> <section> <key>` | Anyone | Shows one setting, its range and its default |
| `/<root> <section> <key> <new_value>` | Operators | Sets a setting |
| `/<root> reset <section> [key]` | Operators | Resets a section, or one setting, to the defaults |

Set and reset are hidden from players who cannot run them. A number suggests its lowest, default and highest value, or only the first two when it has no upper limit. The argument is called `new_value` because Minecraft sends a player only one of two arguments with the same name, the same type and the same arguments after them. `/gamerule` already has a whole number called `value` that suggests nothing, and `/attribute` has a decimal. A choice takes the option's name, and suggests them. An id list takes ids separated by commas or spaces, or `none` for an empty list. An allow list takes `all` for an empty list instead, and refuses `none`. An id map takes `id=true` or `id=false`, separated the same way, such as `minecraft:chest=true,minecraft:barrel=false`. It replaces the whole map, and an id given both `true` and `false` is refused. So is an id with nothing after its colon, such as `minecraft:`, in a list or a map.

`commandGroup(name)` puts the whole tree under a word of its own, such as `/<root> config status`, so the root is free for the mod's other commands. The mod registers those on the same root as usual, in `CommandRegistrationCallback`. The module adds its commands after every mod's, so a `requires` on the mod's root stays in force and covers the settings commands too. An alias reaches every command on the root, the mod's own included, for the players the root is open to.

`commandLayout(CommandLayout.VERBS)` names each setting by its key alone:

| Command | Who | What it does |
| --- | --- | --- |
| `/<root>` or `/<root> list` | Anyone | Lists every visible world setting and its value |
| `/<root> get <key>` | Anyone | Shows one setting, its range and its default |
| `/<root> set <key> <new_value>` | Operators | Sets a setting |
| `/<root> reset <key>` | Operators | Resets one setting to its default |
| `/<root> reset all` | Operators | Resets every world setting to its default |

`commandLayout(CommandLayout.KEYS)` puts the key straight after the root or the group:

| Command | Who | What it does |
| --- | --- | --- |
| `/<root>` or `/<root> help` | Anyone | Lists the commands the caller can run |
| `/<root> status` | Anyone | Lists every visible world setting and its value |
| `/<root> <key>` | Anyone | Shows one setting, its range and its default |
| `/<root> <key> <new_value>` | Operators | Sets a setting |
| `/<root> reset [key]` | Operators | Resets every world setting, or one, to the defaults |

In both of these layouts two settings of one command tree cannot share a key. A world setting and a client setting can, because each has its own tree. In one tree, one key also cannot start another (`mode` and `mode.gold`). No key can have `all` as its first word in `VERBS`, or `status`, `reset` or `help` in `KEYS`. A mod with no commands to keep uses the standard layout, `CommandLayout.SECTIONS`.

`WorldSettings.showStatus(source, SPEC)` sends the list that `status` shows, for a mod that has a command of its own for it. It returns the number of settings listed.

A value out of range, off its step or against a rule is refused with the same reason the screen shows. It is never clamped. Every change is announced to the other operators online as "Changed <mod> settings: <setting> to <value>".

Client settings get their own command root, `/<root>client` by default, that runs on the client and never touches the server. A spec can name it with `clientCommandRoot(root)`, and `clientCommandGroup(name)` and `clientCommandLayout(layout)` do for these commands what `commandGroup` and `commandLayout` do for the world ones. A shared module that only has client settings uses this to give players a short command, as `awareness` does with `/awareness`.

## Sync

- When a player joins, the server sends every world setting. After that it sends only the settings that changed.
- The client keeps its own copy of the synced values and clears it when the player leaves. It never writes the server's copy, because both share one JVM in singleplayer.
- A screen edit sends only the settings the player changed. The server checks who sent it, applies the whole batch at once so the order of dependent edits does not matter, saves, syncs, and answers accepted or refused with a reason.
- An edit that does not decode, holds a number that is not finite, or names an unknown setting is refused whole. Every refused sender is sent the current values again.
- Sizes are capped before they are read.

## Reading Values

| Where | Call |
| --- | --- |
| A world setting, on the server | `WorldSettings.value(SETTING)` |
| A world setting, on the client | `SyncedSettings.value(SETTING)`, the values the server last sent |
| A client setting, on the client | `ClientSettings.value(SETTING)` |

Before the client has heard from a server, `SyncedSettings` gives the defaults. `SyncedSettings.received(SPEC)` says whether the server has sent the spec's settings, for a client that must know that the server has the mod.

`WorldSettings.values(SPEC)` and `SyncedSettings.values(SPEC)` give every world setting at once as `ConfigValues`, for a mod that builds its own settings records from them. `values.get(SETTING)` reads one, `values.with(SETTING, value)` makes a changed copy, and `ConfigValues.defaults(SPEC)` gives the defaults. `ConfigValues.derived` keeps such a record and builds it again only after a setting changes, so it is cheap to read every tick:

```java
private static final Supplier<MyModSettings> SETTINGS =
	ConfigValues.derived(() -> WorldSettings.values(SPEC), MyModSettings::from);
```

`WorldSettings.set(server, SETTING, value)` changes a world setting from the mod's own code. It checks, saves, syncs and announces the change as a command does. It returns the reason when the value is refused, and nothing when it is accepted. A command of the mod's own passes its `ServerCommandSource` in place of the server, so the player who ran it gets the command's reply and not the announcement as well. The command checks permission itself.

`ClientSettings.set(SETTING, value)` changes a client setting from the mod's own client code, with the same checks. It saves the file, runs the setting's `onChange` listeners, and returns the reason when the value is refused.

`WorldSettings.onChange(SETTING, (server, value) -> ...)` runs after an edit changes a world setting, once the change is saved and synced. The mod adds it once, when it initialises and after the spec is registered. It stays for as long as the game runs and hears every world, so it uses the server it is given rather than keeping one.

## The Screen

`ConfigScreens.create(SPEC, parent)` makes the mod's config screen. It is the same screen for every mod.

- Client sections come first, because they are always there and always editable. The client sections of any [other modules](#settings-of-other-modules) follow, then the mod's world sections, in the spec's order.
- Each section has a heading and a one-line description.
- Opened with no world loaded, the world sections are hidden, and one grey line says world settings show when you are in a world.
- Opened by a player who cannot edit, world settings show in vanilla's disabled look with their values still readable, and one line under the heading says why.
- Each row has the label on the left and a 100 x 20 control on the right. Under the label, a grey hint line gives the range, unit and default, such as "1 to 600 ticks, default 40". A choice's hint names only its default. The description follows, wrapped to at most two lines.
- Hovering a row shows its full description in a tooltip. A setting that needs a restart says so there.
- Reset puts every editable setting back to its default in the draft. Nothing is saved until Done. Cancel and Escape throw the draft away.
- A value the screen refuses turns that row's label red and shows the reason above the footer, and Done stays disabled until it is fixed. A refusal from the server does the same and keeps the screen open.
- The open screen follows live changes from the server to rows the player has not edited.
- It uses white labels, grey hints, red for problems and vanilla's chrome, with no colours of its own. It fits at GUI scale 1 to 4 on screens from 240 to 1080 pixels high.

### Lists Of Ids

The button of an `identifierList`, `identifierAllowList` or `identifierFlags` setting opens a screen with one row per id in the registry. Rows are in order of id, and a map puts the ids it already holds first. A search box at the top finds rows by name or id. Done puts the choices in the draft, and nothing is saved until Done on the config screen.

An `identifierAllowList` has an Allow all row above the ids. While it is ON, every id shows ON and cannot be changed. With it OFF, Done stays disabled until at least one id is ON, and a line above the buttons says so. When the client has no ids to list, Allow all cannot be changed.

Items, blocks, entity types and status effects show their own names. An entry of any other registry, a mod's own included, shows the lang key `<registry>.<namespace>.<path>`, such as `enchantment.minecraft.mending`. `<registry>` is the last part of the registry's path. An entry with no such key shows its id.

### Links To Other Screens

A mod with another screen of its own can open it from its config screen:

```java
ScreenLink.register(MyModConfig.SPEC, "config.mymod.style", MyStyleScreen::new);
```

- Each link is a row above the sections, in the order they were registered, whether or not a world is loaded.
- The row needs three lang keys: `config.mymod.style` is its label, `config.mymod.style.description` its description and `config.mymod.style.button` the text on its button.
- The opener is given the config screen as the parent to go back to. Edits that are not saved are still there when the player comes back.
- Register it once, in the client entrypoint.
- A link shows only on the screen of the spec it is registered for. A mod that shows the [settings of other modules](#settings-of-other-modules) does not show their links.

### Settings Of Other Modules

A mod can show the player's own settings from the modules it uses on its screen too. Pass their specs after the parent:

```java
ConfigScreens.create(MyModConfig.SPEC, parent, GunsConfig.SPEC, AwarenessConfig.SPEC, GoreConfig.SPEC)
```

- Each module's client sections come after the mod's own client sections, in the order given, with names and descriptions from the module's lang keys. Its world sections are never shown.
- Done saves each value to its own module's file, and it takes effect at once, as it does from the module's client command. If a file cannot be saved, the screen stays open and says which module and why. Files already saved stay saved, and the edits that were not saved stay on the screen.
- Reset puts these settings back to their module's defaults too.
- Each module registers its own spec, so the mod only passes it.

[`guns`](guns.md#settings), [`awareness`](awareness.md) and [`gore`](gore.md#gore-level) have client settings to show.

## Mod Menu

The module has no Mod Menu class. Each mod keeps one small entry class that returns the shared screen:

```java
public final class MyModMenu implements ModMenuApi {

	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> ConfigScreens.create(MyModConfig.SPEC, parent);
	}
}
```

Mod Menu is compile-only. It is never nested in the jar and never in `depends`, so the built jar holds no `com/terraformersmc` classes. Do not add Mod Menu's `library` badge.

## Lang Keys

Each spec needs these keys, under `config.<modid>` unless the mod sets another prefix with `langPrefix`:

| Key | What it is |
| --- | --- |
| `config.<modid>.title` | The mod's name on the screen and in messages |
| `config.<modid>.<section>.title` | A section heading |
| `config.<modid>.<section>.description` | The line under a section heading |
| `config.<modid>.<section>.<key>` | A setting's label |
| `config.<modid>.<section>.<key>.description` | A setting's description |
| `config.<modid>.<section>.<key>.<option>` | Each option of a choice, in lower case |
| `config.<modid>.<section>.<key>.default` | The default of a runtime choice |

A [link to another screen](#links-to-other-screens) needs its own three keys on top.

The shared wording, such as hint lines, footer buttons, reasons and the no-world line, lives once in the module's own lang files, in 7 languages. A mod rewords any of it by adding the same keys to its own `assets/gb_config/lang/` files.

## Testing A Mod's Settings

| Call | What a test checks with it |
| --- | --- |
| `SPEC.missingLangKeys(keys)` | Lists every lang key the spec needs that `keys` does not hold. A mod runs it over its own lang file to find a setting with no label or description. |
| `ScreenLink.missingLangKeys(langKey, keys)` | The same for a [link to another screen](#links-to-other-screens), whose keys the spec does not know about. It is client code, so it goes in a client test. |
| `ConfigFiles.loadWorld(SPEC, worldRoot)`, `ConfigFiles.loadClient(SPEC, configDir)` | Loads the spec's file from a folder exactly as the game does and returns its `ConfigValues`. The file is written if it is missing, and saved again if loading had to change it. A unit test puts an old settings file in a temporary folder and checks that every value is kept. |
| `SPEC.worldFile()`, `clientFile()`, `commandRoot()`, `clientCommandRoot()` | The names the mod's players rely on |
| `SPEC.worldSettings()` | Lists every world setting of the spec, so a test can go through them all and a setting added later is covered too |
| `WorldSettings.set(server, SETTING, value)` | Sets a world setting that a gametest needs |
| `SettingsSync.CHANNEL` | The payload id that carries world settings. A test player declares it to be sent them, as `declaring(SettingsSync.CHANNEL.id())` on the `gametest` module's `TestPlayerSpec`. |
| `SettingsSync.received(SPEC, payloads)` | Gives the `ConfigValues` a client holds after the payloads a player was sent, in order, or nothing if the client would take none of them for the spec. The client uses the same code. A gametest changes every setting and checks that a joining player and a connected player both hold the new values. |

## Keeping An Old Mod's Names

A mod that already has settings keeps its file, keys and commands, so players lose nothing when it moves onto the module:

| Builder or setting call | What it keeps |
| --- | --- |
| `worldFile(path)`, `clientFile(path)` | The old file paths, relative to the world folder and the config folder |
| `commandRoot(root, aliases...)`, `clientCommandRoot(root)` | The old command names |
| `commandGroup(name)`, `commandLayout(layout)`, `clientCommandGroup(name)`, `clientCommandLayout(layout)` | The old command paths under the root (see [Commands](#commands)) |
| `langPrefix(prefix)`, and `langKey` on a section or setting | The old lang keys |
| `jsonKey` on a section or setting | The old JSON layout, including settings at the top of the file or nested deeper (see [Files](#files)) |
| `legacyReader(reader)` | Turns a file at the same path with no `schemaVersion`, or an older one, into the current layout. It gets the whole old file, version included. |
| `legacyWorldFile(path, reader)`, `legacyClientFile(path, reader)` | Reads an old file at another path when the new file does not exist yet |
| `schemaVersion(version)` | Raises the file's schema version when the layout changes |
