# Engineering Standards

These standards apply to every mod in this family: Dogs Unleashed, Hardwired, HeistCraft, Horses Unbridled, Loot Lock, Nightborn, Teleport Effects, Total Storage and Volley, and to the shared library they build on. They exist because the same decisions kept being re-made from memory.

Dogs Unleashed is the reference implementation. When this document and that codebase disagree, the codebase is probably right and this document needs updating.

## Multiplayer First

Every mod is designed for a dedicated server with many players, and single player is treated as the special case where the server happens to have one client. This is the opposite of the usual assumption and it changes design constantly.

Practical consequences:

- **The server owns all state that matters.** Anything a modified client could lie about must be decided server-side. If a client can suppress its own animation, cheat a cooldown, or claim an item it does not have, the design is wrong.
- **Clients receive state, they do not compute it.** A client-side value exists for rendering and prediction. It never drives an enforcement decision.
- **Two players are always the test case.** Ask what happens when two players do the same thing to the same object in the same tick, and write a test for it. Most of the genuinely hard bugs in these mods live here.
- **Assume different players see different things.** Departure and arrival in a teleport have different audiences. Two players at the same chest have different open screens. Broadcast accordingly, and never assume the acting player is the only one who needs telling.
- **Side separation is structural, not incidental.** Client-only code lives in the client source set. A dedicated server must start without loading a single client class, and the repository's side-safety verification enforces this.

## Configuration Through An OP-Gated CLI

**Every option a mod supports must be configurable from the command line by a server operator.** Not most options. Every option.

A server owner without a client mod, working over SSH on a headless box, must be able to configure the mod completely. Graphical configuration screens are a convenience layered on top, never the only way in.

Every mod builds its settings on the shared `config` module, as [docs/config.md](config.md) describes. It gives each mod these rules without writing them again:

- Settings are declared once, in sections, with their defaults and bounds beside each setting.
- World settings are saved as JSON in the world save directory, so configuration is per world rather than global.
- They load each time the world's save is opened, before the server starts, because some values are needed that early, such as spawn settings read while biome changes are applied.
- A missing file yields defaults and writes them out. A malformed file falls back to defaults, logs clearly, and preserves the broken file rather than overwriting it.
- Out-of-range values are clamped on load rather than rejected, so a bad edit never prevents a server starting. An edit with an out-of-range value is refused, never clamped.
- Mutating commands require **OP permission level 2**.
- Configuration changes sync to connected clients, so client-side UI reflects live server state.
- Every setting reachable from a configuration screen is also reachable from the command tree, and the two share their validation rather than reimplementing it.

## Code Structure

- **Single Responsibility Principle.** One class, one concern. Extract a collaborator rather than growing a class sideways.
- **No class exceeds 700 lines.** A class approaching the limit is split along responsibility seams, into small extracted helpers.
- **Unit tests map one to one onto classes.** A test exercising `MobSpawnRules` is named `MobSpawnRulesTest` and lives in the matching package under `src/test/java`. A test named after a scenario rather than a class is a test nobody can find.
- **A test with no class behind it is named after what it checks.** Tests that check asset files or build config, rather than a class, end in `AssetsTest` or `RuleTest` and sit in the package of the feature they guard, for example `clothing/ClothingAssetsTest` or `NoCommentsRuleTest`.
- **Logic worth testing has no Minecraft dependency.** Comparators, matchers, filter evaluation, and routing decisions are pure functions over plain data, so they are unit testable without a running game. Where this is possible it is not optional.

## Testing

- Any new behavioural code ships with unit tests in the same pull request. Documentation-only and configuration-only changes are exempt. Wiring classes (entrypoints, registration, networking, mixins and client renderers) and classes that only work on a live entity in a world have no unit test of their own. Their rules live in small pure classes that do, and gametests run the wiring.
- Gametests cover behaviour that only exists in a running world: block interactions, networking, persistence across reload, and anything involving more than one player.
- Gametests share nothing. Each one runs in its own batch, since the tests of one batch run at the same time in one world, and sets any shared state it needs, such as gun overrides, when it starts. A target that takes damage from the world, such as a zombie burning in daylight, is not a fair measure: use one that cannot, such as a husk or an iron golem.
- A test never schedules two tasks that depend on each other for the same tick. Minecraft keeps a test's timed tasks in a hash map, so tasks on one tick run in no fixed order.
- Gametests do not use `maxAttempts` or `requiredSuccesses`. On Minecraft 1.21.1 the headless server that `runGametest` and CI use counts a failed first attempt as a failed run, even when a retry is queued, so these settings protect nothing. A test that flakes gets fixed, or tracked in its own issue.
- Anything that moves items or grants rewards gets a test asserting **conservation**: the total in the world before equals the total after. Absence of an exception is not evidence of correctness.

## Compatibility

- **Work with vanilla wherever possible.** A feature that only works on the mod's own blocks is worth much less than one that works on the blocks players already have. Where a feature genuinely cannot apply to vanilla content, say so explicitly rather than leaving it ambiguous.
- **Optional integrations degrade cleanly.** EMI, JEI and Mod Menu are supported without being declared as dependencies. The mod loads and runs correctly with none of them installed, and no class referencing their types loads when they are absent.
- **Do not assume the player's video settings.** Particles are culled on reduced particle settings, and a meaningful number of players run Minimal. An effect whose readability depends on particles is invisible to them. Silhouettes must be geometry.

## Documentation

- Every change updates the documentation it invalidates, in the same pull request.
- Reasoning behind an architectural decision belongs in an architecture decision record under `docs/adr/`, not in a comment and not in a commit message.
- **The source carries no comments at all.** Not explanatory ones, not javadoc, not "why" ones. Naming and structure carry the meaning, and anything that genuinely needs explaining is either a decision record or a sign the code should be reshaped until it does not. Dogs Unleashed enforces this with Checkstyle rather than trusting memory: a single `MatchXpath` rule over the parsed comment nodes fails the build at `file:line` on any Java source in any source set, javadoc included, and never edits source to do it. A unit test runs that rule against a fixture of every comment form and every comment-like string literal, so the gate cannot silently stop gating. Build scripts and property files are outside it and keep their comments. See Dogs Unleashed's [ADR 0001](https://github.com/grabartley/minecraft-dogs-unleashed/blob/main/docs/adr/0001-a-linter-forbids-comments-rather-than-a-formatter-stripping-them.md) for why a linter does this and a formatter must not. Total Storage and More Doors run the same gate, recorded in their own ADRs 0034 and 0013; Total Storage took the decision first.
