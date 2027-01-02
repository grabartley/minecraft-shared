# Predicates

The `predicates` module (mod id `gb_predicates`) tells a mod whether an entity matches a [predicate](https://minecraft.wiki/w/Predicate) from a data pack.

`EntityPredicates.matches(entity, predicate)` looks the predicate up by its id, such as `nightborn:downed_elsewhere` for `data/nightborn/predicate/downed_elsewhere.json`, and tests it. The predicate sees the entity as `this` and its position as the origin, as it does in an `execute if predicate` command.

- It is false when no data pack has the predicate, so a data pack can turn a rule off by replacing the file with one that never matches.
- It reads the loaded data packs on every call, so a change applies straight after `/reload`.
- Predicates are only loaded on the server. An entity on the client is refused with an `IllegalArgumentException`.

## Recognising Another Mod's State

A mod that saves an attachment on an entity puts it in the entity's data under `fabric:attachments`. Another mod can match it there without naming any of its classes or asking whether it is installed. This one matches every entity that has the `heistcraft:downed` attachment, whatever is in it:

```json
{
	"condition": "minecraft:entity_properties",
	"entity": "this",
	"predicate": {
		"nbt": "{\"fabric:attachments\":{\"heistcraft:downed\":{}}}"
	}
}
```

`{}` matches any attachment saved as a compound. One saved as a single value, such as a string or a number, has to be matched by that value.

Only attachments registered as persistent are in the data. Without the other mod nothing has the attachment, so nothing matches.

## What A Call Costs

A predicate with an `nbt` condition writes out all of the entity's data each time it is tested. That is fine for one player pressing a key. Do not ask it every tick about every mob.

`EntityPredicatesGameTest` in the test server proves the attachment case.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
